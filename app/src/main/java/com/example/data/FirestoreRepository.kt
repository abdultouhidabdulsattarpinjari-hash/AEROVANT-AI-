package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AccountApprovalStatus
import com.example.model.AdBenefitPolicy
import com.example.model.AdFreeOption
import com.example.model.AdRewardClaimResult
import com.example.model.AdWatchBenefit
import com.example.model.CreditTransaction
import com.example.model.StreakCheckInResult
import com.example.model.StreakRewardPolicy
import com.example.model.StudentHistoryEntry
import com.example.model.StudentPreferences
import com.example.model.AerovantPremiumTheme
import com.example.model.AerovantThemeAppearanceMode
import com.example.model.AerovantThemeSpec
import com.example.model.ExtendedThemeEntitlementPolicy
import com.example.model.OwnerEntitlementPolicy
import com.example.model.SubscriptionTier
import com.example.model.ThemeEntitlementPolicy
import com.example.model.ThemeEntitlementResolution
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import com.example.model.WorkspaceItem
import com.example.model.hasAdFreeAccess
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "FirestoreRepo"

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
            put("phoneNumber", provider.phoneNumber)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("phoneNumber", currentUser?.phoneNumber)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before performing database operations.")
    }

    private fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun assertApprovedWallet(wallet: UserWallet, hasOwnerClaim: Boolean = false) {
        if (!UserEntitlementService.canRunProtectedAi(wallet, hasOwnerClaim)) {
            val status = AccountApprovalStatus.fromId(wallet.accountStatus)
            throw SecurityException(
                "Account access blocked (${status.label}). Administrator approval is required before using protected features."
            )
        }
    }

    // 1. Observe User Wallet (fail-closed: missing accountStatus normalizes to PENDING for non-owners)
    fun observeUserWallet(userId: String): Flow<UserWallet?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    val raw = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (raw == null) {
                        null
                    } else if (!raw.isOwner && snapshot.getString("accountStatus").isNullOrBlank()) {
                        raw.copy(accountStatus = AccountApprovalStatus.PENDING.id)
                    } else {
                        raw
                    }
                } else {
                    null
                }
            }

    /**
     * Forces a fresh server read of `/users/{userId}` (used by Refresh Status on the approval gate).
     */
    suspend fun fetchUserWalletFromServer(userId: String): Result<UserWallet?> {
        return try {
            val snapshot = db.collection("users").document(userId).get(Source.SERVER).await()
            if (!snapshot.exists()) return Result.success(null)
            val raw = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val normalized = if (raw != null && !raw.isOwner && snapshot.getString("accountStatus").isNullOrBlank()) {
                raw.copy(accountStatus = AccountApprovalStatus.PENDING.id)
            } else {
                raw
            }
            Result.success(normalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks server-protected `/owners/{userId}` binding.
     */
    suspend fun isOwnerRegistryBound(userId: String): Boolean {
        return try {
            val doc = db.collection("owners").document(userId).get(Source.SERVER).await()
            doc.exists() && doc.getBoolean("active") == true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Server-enforced Owner verification & in-place account repair/migration.
     * ZERO client-side email matching: Firestore Security Rules evaluate `isOwnerMaster()`
     * strictly on Google's servers. Normal users and normal Admins receive PERMISSION_DENIED
     * immediately and return null; the verified Owner binds `/owners/{uid}` and repairs
     * `/users/{uid}` in place while preserving UID and existing data.
     */
    suspend fun attemptServerVerifiedOwnerSync(
        userId: String,
        email: String = "",
        displayName: String = "",
        phoneNumber: String = ""
    ): UserWallet? {
        return try {
            val ownerDocRef = db.collection("owners").document(userId)
            ownerDocRef.set(
                mapOf(
                    "uid" to userId,
                    "role" to "OWNER",
                    "active" to true,
                    "permanent" to true,
                    "verifiedViaGoogle" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()

            val userRef = db.collection("users").document(userId)
            val snap = userRef.get(Source.SERVER).await()
            val ownerPatch = mutableMapOf<String, Any>(
                "isOwner" to true,
                "role" to "owner",
                "accountStatus" to AccountApprovalStatus.APPROVED.id,
                "accountStatusReason" to "",
                "planId" to SubscriptionTier.ULTRA_PRO.id,
                "adsRemoved" to true,
                "subscriptionExpiresAtMs" to 0L,
                "lastLoginAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                val existing = snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing?.displayName.isNullOrBlank() && displayName.isNotBlank()) {
                    ownerPatch["displayName"] = displayName
                }
                if (existing?.phoneNumber.isNullOrBlank() && phoneNumber.isNotBlank()) {
                    ownerPatch["phoneNumber"] = phoneNumber
                }
                userRef.update(ownerPatch).await()
            } else {
                val initialOwnerDoc = mapOf(
                    "userId" to userId,
                    "email" to email,
                    "phoneNumber" to phoneNumber,
                    "displayName" to displayName.ifBlank { "AEROVANT Owner" },
                    "planId" to SubscriptionTier.ULTRA_PRO.id,
                    "role" to "owner",
                    "isOwner" to true,
                    "accountStatus" to AccountApprovalStatus.APPROVED.id,
                    "accountStatusReason" to "",
                    "loginMethod" to "GOOGLE",
                    "creditsBalance" to 999_999L,
                    "lifetimeCreditsEarned" to 999_999L,
                    "lifetimeCreditsSpent" to 0L,
                    "lastDailyClaimDate" to getTodayDateString(),
                    "streakCount" to 0L,
                    "lastCheckInDate" to "",
                    "adsWatchedToday" to 0L,
                    "lastAdDate" to getTodayDateString(),
                    "watermarkFreePasses" to 0L,
                    "freeToolPasses" to 0L,
                    "adsRemoved" to true,
                    "adsRemovedUntilMs" to 0L,
                    "selectedThemeId" to AerovantPremiumTheme.MIDNIGHT_PRO.id,
                    "savedPremiumThemeId" to "",
                    "themeRevertedOnExpiry" to false,
                    "themeModeId" to AerovantThemeAppearanceMode.AUTO.id,
                    "unlockedThemeIds" to emptyList<String>(),
                    "themeRewardAdsProgress" to 0L,
                    "themeRewardAdsWatchedToday" to 0L,
                    "lastThemeRewardAdDate" to "",
                    "ownedIconIds" to listOf("icon_01"),
                    "selectedIconId" to "icon_01",
                    "subscriptionExpiresAtMs" to 0L,
                    "lastLoginAtMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(initialOwnerDoc).await()
            }

            // Record immutable Owner verification/repair audit log
            runCatching {
                db.collection("audit_logs").document().set(
                    mapOf(
                        "actorUid" to userId,
                        "actorRole" to "owner",
                        "action" to "OWNER_ACCOUNT_REPAIRED",
                        "targetId" to userId,
                        "details" to "Server-verified Owner Master entitlement synced in place preserving UID.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val updatedSnap = userRef.get(Source.SERVER).await()
            updatedSnap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserWallet(
                    id = userId,
                    userId = userId,
                    email = email,
                    displayName = displayName,
                    phoneNumber = phoneNumber,
                    planId = SubscriptionTier.ULTRA_PRO.id,
                    role = "owner",
                    isOwner = true,
                    adsRemoved = true,
                    accountStatus = AccountApprovalStatus.APPROVED.id,
                    creditsBalance = 999_999L
                )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Expected PERMISSION_DENIED for all non-Owner accounts — fail closed cleanly.
            null
        }
    }

    // 2. Initialize or fetch User Wallet (Verified Owner -> auto-APPROVED; all other new users -> strict PENDING)
    suspend fun getOrCreateUserWallet(
        userId: String,
        email: String = "",
        displayName: String = "",
        phoneNumber: String = "",
        loginMethod: String = "GOOGLE"
    ): Result<UserWallet> {
        val docPath = "users/$userId"
        return try {
            // Step A: Attempt server-enforced Owner verification & in-place repair first
            val verifiedOwnerWallet = attemptServerVerifiedOwnerSync(
                userId = userId,
                email = email,
                displayName = displayName,
                phoneNumber = phoneNumber
            )
            if (verifiedOwnerWallet != null) {
                return Result.success(verifiedOwnerWallet)
            }

            // Step B: Standard user path (strict PENDING on create, fail-closed on missing status)
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()

            if (snapshot.exists()) {
                val parsed = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserWallet(
                        userId = userId,
                        email = email,
                        phoneNumber = phoneNumber,
                        displayName = displayName,
                        accountStatus = AccountApprovalStatus.PENDING.id,
                        loginMethod = loginMethod
                    )
                val existing = if (!parsed.isOwner && snapshot.getString("accountStatus").isNullOrBlank()) {
                    parsed.copy(accountStatus = AccountApprovalStatus.PENDING.id)
                } else {
                    parsed
                }

                val updates = mutableMapOf<String, Any>(
                    "lastLoginAtMs" to System.currentTimeMillis()
                )
                if (existing.phoneNumber.isBlank() && phoneNumber.isNotBlank()) {
                    updates["phoneNumber"] = phoneNumber
                }
                if (existing.displayName.isBlank() && displayName.isNotBlank()) {
                    updates["displayName"] = displayName
                }
                if (existing.loginMethod.isBlank() && loginMethod.isNotBlank()) {
                    updates["loginMethod"] = loginMethod
                }
                updates["updatedAt"] = FieldValue.serverTimestamp()
                runCatching { docRef.update(updates).await() }
                Result.success(
                    existing.copy(
                        phoneNumber = existing.phoneNumber.ifBlank { phoneNumber },
                        displayName = existing.displayName.ifBlank { displayName }
                    )
                )
            } else {
                val initialCredits = 50L
                val initialPlan = SubscriptionTier.FREE.id
                val payload = mapOf(
                    "userId" to userId,
                    "email" to email,
                    "phoneNumber" to phoneNumber,
                    "displayName" to displayName,
                    "planId" to initialPlan,
                    "role" to "user",
                    "accountStatus" to AccountApprovalStatus.PENDING.id,
                    "accountStatusReason" to "",
                    "loginMethod" to loginMethod,
                    "lastLoginAtMs" to System.currentTimeMillis(),
                    "creditsBalance" to initialCredits,
                    "lifetimeCreditsEarned" to initialCredits,
                    "lifetimeCreditsSpent" to 0L,
                    "lastDailyClaimDate" to getTodayDateString(),
                    "streakCount" to 0L,
                    "lastCheckInDate" to "",
                    "adsWatchedToday" to 0L,
                    "lastAdDate" to getTodayDateString(),
                    "watermarkFreePasses" to 0L,
                    "freeToolPasses" to 0L,
                    "adsRemoved" to false,
                    "adsRemovedUntilMs" to 0L,
                    "selectedThemeId" to AerovantPremiumTheme.MIDNIGHT_PRO.id,
                    "savedPremiumThemeId" to "",
                    "themeRevertedOnExpiry" to false,
                    "themeModeId" to AerovantThemeAppearanceMode.AUTO.id,
                    "unlockedThemeIds" to emptyList<String>(),
                    "themeRewardAdsProgress" to 0L,
                    "themeRewardAdsWatchedToday" to 0L,
                    "lastThemeRewardAdDate" to "",
                    "ownedIconIds" to emptyList<String>(),
                    "selectedIconId" to "icon_01",
                    "subscriptionExpiresAtMs" to 0L,
                    "isOwner" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                val newWallet = UserWallet(
                    id = userId,
                    userId = userId,
                    email = email,
                    phoneNumber = phoneNumber,
                    displayName = displayName,
                    planId = initialPlan,
                    role = "user",
                    accountStatus = AccountApprovalStatus.PENDING.id,
                    loginMethod = loginMethod,
                    creditsBalance = initialCredits,
                    streakCount = 0L,
                    lastCheckInDate = "",
                    isOwner = false
                )
                Result.success(newWallet)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // 3. Claim Daily Free Credits
    suspend fun claimDailyCredits(userId: String): Result<String> {
        val docPath = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Wallet not found"))
            assertApprovedWallet(wallet)

            val today = getTodayDateString()
            if (wallet.lastDailyClaimDate == today) {
                return Result.failure(IllegalStateException("Daily credits already claimed for today. Come back tomorrow!"))
            }

            val reward = 50L
            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "creditsBalance" to FieldValue.increment(reward),
                    "lifetimeCreditsEarned" to FieldValue.increment(reward),
                    "lastDailyClaimDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val txRef = db.collection("users").document(userId).collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to userId,
                    "amount" to reward,
                    "type" to "DAILY_FREE",
                    "description" to "Daily 50 free credits refreshed",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success("Claimed 50 Daily Free Credits!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 4. Consecutive Daily Check-In Streak (atomic Firestore transaction awarding bonus AI credits every consecutive day)
    suspend fun checkInDailyStreak(userId: String): Result<StreakCheckInResult> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val nowMs = System.currentTimeMillis()
            val today = StreakRewardPolicy.todayDateString(nowMs)
            val yesterday = StreakRewardPolicy.yesterdayDateString(nowMs)

            val result = db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Wallet not found")
                assertApprovedWallet(wallet)

                val nextStreak = StreakRewardPolicy.resolveNextStreakDay(
                    currentStreak = wallet.streakCount,
                    lastCheckInDate = wallet.lastCheckInDate,
                    todayDate = today,
                    yesterdayDate = yesterday
                ) ?: throw IllegalStateException("Already checked in today! Open again tomorrow to keep your streak alive.")

                val wasReset = wallet.lastCheckInDate.isNotBlank() &&
                    wallet.lastCheckInDate != yesterday &&
                    wallet.streakCount > 0L

                val reward = StreakRewardPolicy.rewardForStreakDay(nextStreak)
                val isMilestone = (nextStreak % 7L == 0L)

                val updates = mutableMapOf<String, Any>(
                    "streakCount" to nextStreak,
                    "lastCheckInDate" to today,
                    "creditsBalance" to FieldValue.increment(reward.credits),
                    "lifetimeCreditsEarned" to FieldValue.increment(reward.credits),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (reward.freeToolPasses > 0L) {
                    updates["freeToolPasses"] = FieldValue.increment(reward.freeToolPasses)
                }
                tx.update(docRef, updates)

                val passNote = if (reward.freeToolPasses > 0L) " + ${reward.freeToolPasses} Free Tool Pass" else ""
                val txRef = db.collection("users").document(uid).collection("transactions").document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to reward.credits,
                        "type" to "STREAK_BONUS",
                        "description" to "Day $nextStreak Daily Check-In Streak (+${reward.credits} credits$passNote)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val msg = when {
                    isMilestone -> "Day $nextStreak Milestone! +${reward.credits} AI credits & +${reward.freeToolPasses} Free Tool Pass awarded!"
                    wasReset -> "Welcome back! Day 1 check-in streak started (+${reward.credits} AI credits)."
                    else -> "Day $nextStreak Check-In Streak! +${reward.credits} bonus AI credits awarded!"
                }

                StreakCheckInResult(
                    streakDay = nextStreak,
                    creditsAwarded = reward.credits,
                    freeToolPassesAwarded = reward.freeToolPasses,
                    wasStreakReset = wasReset,
                    isMilestone = isMilestone,
                    message = msg
                )
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 5. Watch Rewarded / Rewarded Interstitial Ad Extra Benefits (atomic transaction, max 15/day + streak milestones)
    suspend fun claimAdRewardDetailed(
        userId: String,
        benefit: AdWatchBenefit = AdWatchBenefit.CREDITS_PACK,
        adNetworkSource: String = "Rewarded Ad"
    ): Result<AdRewardClaimResult> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val today = getTodayDateString()

            val claimResult = db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Wallet not found")
                assertApprovedWallet(wallet)

                val currentAds = AdBenefitPolicy.effectiveAdsWatchedToday(
                    adsWatchedToday = wallet.adsWatchedToday,
                    lastAdDate = wallet.lastAdDate,
                    todayDate = today
                )

                val breakdown = AdBenefitPolicy.computeAdRewardBreakdown(
                    currentAdsToday = currentAds,
                    benefit = benefit,
                    previousBalance = wallet.creditsBalance,
                    adNetworkSource = adNetworkSource
                ) ?: throw IllegalStateException("Daily maximum of ${AdBenefitPolicy.DAILY_AD_LIMIT} ad rewards reached for today. Come back tomorrow!")

                val updates = mutableMapOf<String, Any>(
                    "adsWatchedToday" to breakdown.adsWatchedToday.toLong(),
                    "lastAdDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (breakdown.totalCreditsAwarded > 0L) {
                    updates["creditsBalance"] = FieldValue.increment(breakdown.totalCreditsAwarded)
                    updates["lifetimeCreditsEarned"] = FieldValue.increment(breakdown.totalCreditsAwarded)
                }
                if (breakdown.watermarkFreePassesAwarded > 0L) {
                    updates["watermarkFreePasses"] = FieldValue.increment(breakdown.watermarkFreePassesAwarded)
                }
                if (breakdown.freeToolPassesAwarded > 0L) {
                    updates["freeToolPasses"] = FieldValue.increment(breakdown.freeToolPassesAwarded)
                }

                tx.update(docRef, updates)

                val description = buildString {
                    append("${benefit.title} ($adNetworkSource): ${benefit.badgeText}")
                    if (breakdown.milestoneLabel != null) {
                        append(" + ${breakdown.milestoneLabel}")
                    }
                }.take(245)

                val txRef = db.collection("users").document(uid).collection("transactions").document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to breakdown.totalCreditsAwarded,
                        "type" to "AD_REWARD",
                        "description" to description,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                breakdown
            }.await()

            Result.success(claimResult)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimAdReward(
        userId: String,
        benefit: AdWatchBenefit = AdWatchBenefit.CREDITS_PACK,
        adNetworkSource: String = "Rewarded Ad"
    ): Result<String> {
        return claimAdRewardDetailed(
            userId = userId,
            benefit = benefit,
            adNetworkSource = adNetworkSource
        ).map { it.message }
    }

    // 5b. Consume 1 Watermark-Free HD Pass when exporting/saving on Free tier
    suspend fun consumeWatermarkFreePass(userId: String, contextLabel: String): Result<Boolean> {
        val docPath = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(false)
            val tier = SubscriptionTier.fromId(wallet.planId)
            if (wallet.isOwner || !tier.hasWatermark) {
                return Result.success(true)
            }
            if (wallet.watermarkFreePasses <= 0L) {
                return Result.success(false)
            }
            docRef.update(
                mapOf(
                    "watermarkFreePasses" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Log.d(TAG, "Consumed 1 Watermark-Free HD Pass for $contextLabel")
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 6. Deduct Credits (or consume Free Ad Tool Pass) for Successful Tool Execution
    suspend fun deductCredits(userId: String, toolId: String, cost: Int, toolName: String): Result<Unit> {
        if (cost <= 0) return Result.success(Unit)
        val docPath = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Wallet not found"))
            assertApprovedWallet(wallet)

            val today = StreakRewardPolicy.todayDateString()
            val isStudentTool = StudentToolRegistry.allTools.any { it.id == toolId } || toolId.startsWith("student_")
            val sameMissionDay = wallet.dailyMissionDate == today

            fun buildMissionProgressUpdates(): Map<String, Any> {
                val updates = mutableMapOf<String, Any>(
                    "dailyMissionDate" to today
                )
                if (sameMissionDay) {
                    updates["dailyToolsRunCount"] = FieldValue.increment(1L)
                    if (isStudentTool) {
                        updates["dailyStudentToolsRunCount"] = FieldValue.increment(1L)
                    }
                } else {
                    updates["dailyToolsRunCount"] = 1L
                    updates["dailyStudentToolsRunCount"] = if (isStudentTool) 1L else 0L
                    updates["dailyInviteShared"] = false
                    updates["claimedMissionIdsToday"] = emptyList<String>()
                }
                return updates
            }

            // Owner accounts have unlimited balance, but still log usage transactions & mission progress
            if (wallet.isOwner) {
                val batch = db.batch()
                val ownerUpdates = buildMissionProgressUpdates().toMutableMap().apply {
                    put("lifetimeCreditsSpent", FieldValue.increment(cost.toLong()))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(docRef, ownerUpdates)
                val txRef = db.collection("users").document(userId).collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to userId,
                        "amount" to -cost.toLong(),
                        "type" to "TOOL_EXECUTION",
                        "toolId" to toolId,
                        "description" to "Ran $toolName",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                return Result.success(Unit)
            }

            // If user earned a Free AI Tool Pass by watching ads, spend 1 pass instead of deducting credits
            if (wallet.freeToolPasses > 0L) {
                val batch = db.batch()
                val passUpdates = buildMissionProgressUpdates().toMutableMap().apply {
                    put("freeToolPasses", FieldValue.increment(-1L))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(docRef, passUpdates)
                val txRef = db.collection("users").document(userId).collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to userId,
                        "amount" to 0L,
                        "type" to "TOOL_EXECUTION",
                        "toolId" to toolId,
                        "description" to "Ran $toolName (Free Ad Tool Pass • saved $cost cr)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                return Result.success(Unit)
            }

            if (wallet.creditsBalance < cost) {
                return Result.failure(IllegalStateException("Insufficient credits (Balance: ${wallet.creditsBalance}, Required: $cost). Watch an ad for extra benefits or upgrade."))
            }

            val batch = db.batch()
            val creditUpdates = buildMissionProgressUpdates().toMutableMap().apply {
                put("creditsBalance", FieldValue.increment(-cost.toLong()))
                put("lifetimeCreditsSpent", FieldValue.increment(cost.toLong()))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(docRef, creditUpdates)

            val txRef = db.collection("users").document(userId).collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to userId,
                    "amount" to -cost.toLong(),
                    "type" to "TOOL_EXECUTION",
                    "toolId" to toolId,
                    "description" to "Ran $toolName",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 7. Change Subscription Plan
    suspend fun updatePlan(userId: String, newPlanId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val tier = SubscriptionTier.fromId(newPlanId)
            val docRef = db.collection("users").document(userId)

            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "planId" to tier.id,
                    "creditsBalance" to FieldValue.increment(tier.monthlyCredits.toLong()),
                    "lifetimeCreditsEarned" to FieldValue.increment(tier.monthlyCredits.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val txRef = db.collection("users").document(userId).collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to userId,
                    "amount" to tier.monthlyCredits.toLong(),
                    "type" to "SUBSCRIPTION",
                    "description" to "Upgraded to ${tier.displayName} (+${tier.monthlyCredits} credits)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 7a. Remove Banner Ads using Earned Credits (7-Day Pass or Lifetime Unlock)
    suspend fun unlockAdFreeWithCredits(userId: String, option: AdFreeOption): Result<String> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Wallet not found"))
            assertApprovedWallet(wallet)

            val tier = SubscriptionTier.fromId(wallet.planId)
            if (wallet.isOwner || tier.isPro) {
                return Result.success("Your ${tier.displayName} tier already includes Ad-Free access!")
            }
            if (wallet.adsRemoved) {
                return Result.success("Lifetime Ad-Free access is already active on your account!")
            }

            if (wallet.creditsBalance < option.creditCost) {
                return Result.failure(
                    IllegalStateException(
                        "Need ${option.creditCost} credits (Balance: ${wallet.creditsBalance}). Watch rewarded ads or claim daily credits."
                    )
                )
            }

            val nowMs = System.currentTimeMillis()
            val updates = mutableMapOf<String, Any>(
                "creditsBalance" to FieldValue.increment(-option.creditCost),
                "lifetimeCreditsSpent" to FieldValue.increment(option.creditCost),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val successMsg: String
            when (option) {
                AdFreeOption.SEVEN_DAYS -> {
                    val baseMs = maxOf(nowMs, wallet.adsRemovedUntilMs)
                    val newUntilMs = baseMs + (option.durationDays.toLong() * 86_400_000L)
                    updates["adsRemovedUntilMs"] = newUntilMs
                    successMsg = "7-Day Ad-Free Pass activated! Banner ads are now hidden."
                }
                AdFreeOption.LIFETIME -> {
                    updates["adsRemoved"] = true
                    successMsg = "Lifetime Ad-Free Unlock activated! Banner ads permanently removed."
                }
            }

            val batch = db.batch()
            batch.update(docRef, updates)

            val txRef = db.collection("users").document(uid).collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "amount" to -option.creditCost,
                    "type" to "AD_FREE_UNLOCK",
                    "description" to "${option.title} unlocked (-${option.creditCost} credits)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(successMsg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 7b. Observe Credit & Token Transactions Ledger
    fun observeCreditTransactions(userId: String): Flow<List<CreditTransaction>> =
        db.collection("users").document(userId).collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CreditTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    // 8. Observe Workspace Items
    fun observeWorkspaceItems(userId: String): Flow<List<WorkspaceItem>> =
        db.collection("users").document(userId).collection("workspace")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WorkspaceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }

    // 9. Add to Workspace
    suspend fun saveWorkspaceItem(item: WorkspaceItem): Result<String> {
        val uid = requireUserId()
        val docPath = "users/$uid/workspace"
        return try {
            val docRef = db.collection("users").document(uid).collection("workspace").document()
            val payload = mapOf(
                "userId" to uid,
                "toolId" to item.toolId,
                "toolName" to item.toolName,
                "category" to item.category,
                "title" to item.title.ifBlank { item.toolName },
                "inputSummary" to item.inputSummary,
                "content" to item.content,
                "mediaUrl" to item.mediaUrl,
                "mediaType" to item.mediaType,
                "isFavorite" to item.isFavorite,
                "hasWatermark" to item.hasWatermark,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // 10. Delete Workspace Item
    suspend fun deleteWorkspaceItem(itemId: String): Result<Unit> {
        val uid = requireUserId()
        val docPath = "users/$uid/workspace/$itemId"
        return try {
            db.collection("users").document(uid).collection("workspace").document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // 11. Toggle Favorite
    suspend fun toggleFavorite(itemId: String, isFavorite: Boolean): Result<Unit> {
        val uid = requireUserId()
        val docPath = "users/$uid/workspace/$itemId"
        return try {
            db.collection("users").document(uid).collection("workspace").document(itemId)
                .update(
                    mapOf(
                        "isFavorite" to isFavorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =========================================================================
    // STUDENT ZONE: STUDY HISTORY, FAVORITES, RECENTS & ADMIN CREDIT COSTS
    // =========================================================================

    fun observeStudentHistory(userId: String): Flow<List<StudentHistoryEntry>> =
        db.collection("users").document(userId).collection("student_history")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StudentHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun saveStudentHistory(entry: StudentHistoryEntry): Result<String> {
        val uid = requireUserId()
        val docPath = "users/$uid/student_history"
        return try {
            val docRef = db.collection("users").document(uid).collection("student_history").document()
            val payload = mapOf(
                "userId" to uid,
                "toolId" to entry.toolId.take(100),
                "toolName" to entry.toolName.take(150),
                "category" to entry.category.take(100),
                "language" to entry.language.take(60),
                "inputSummary" to entry.inputSummary.take(500),
                "output" to entry.output.take(195_000),
                "creditsUsed" to entry.creditsUsed.coerceAtLeast(0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentHistory(entryId: String): Result<Unit> {
        val uid = requireUserId()
        val docPath = "users/$uid/student_history/$entryId"
        return try {
            db.collection("users").document(uid).collection("student_history").document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudentPreferences(userId: String): Flow<StudentPreferences> =
        db.collection("users").document(userId).collection("student_prefs").document("default")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    StudentPreferences()
                } else {
                    val favs = (snapshot.get("favoriteToolIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val recents = (snapshot.get("recentToolIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    StudentPreferences(favoriteToolIds = favs, recentToolIds = recents)
                }
            }

    suspend fun saveStudentPreferences(
        userId: String,
        favoriteToolIds: List<String>,
        recentToolIds: List<String>
    ): Result<Unit> {
        val docPath = "users/$userId/student_prefs/default"
        return try {
            val payload = mapOf(
                "favoriteToolIds" to favoriteToolIds.distinct().take(60),
                "recentToolIds" to recentToolIds.distinct().take(15),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("student_prefs").document("default")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudentToolCosts(): Flow<Map<String, Int>> =
        db.collection("admin_config").document("student_tool_costs")
            .snapshots()
            .map { snapshot ->
                val rawMap = snapshot.get("costs") as? Map<*, *> ?: emptyMap<Any?, Any?>()
                rawMap.entries.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val intVal = (v as? Number)?.toInt() ?: return@mapNotNull null
                    key to intVal.coerceIn(1, 50)
                }.toMap()
            }

    suspend fun updateStudentToolCost(toolId: String, newCost: Int): Result<Unit> {
        val docPath = "admin_config/student_tool_costs"
        return try {
            val docRef = db.collection("admin_config").document("student_tool_costs")
            val snap = docRef.get().await()
            val existing = (snap.get("costs") as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val num = (v as? Number)?.toInt() ?: return@mapNotNull null
                    key to num
                }
                ?.toMap()
                ?.toMutableMap()
                ?: mutableMapOf()

            existing[toolId] = newCost.coerceIn(1, 50)
            docRef.set(
                mapOf(
                    "costs" to existing,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudyProgress(userId: String): Flow<com.example.model.StudyProgressSnapshot> =
        db.collection("users").document(userId).collection("study_progress").document("default")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    com.example.model.StudyProgressSnapshot(userId = userId)
                } else {
                    snapshot.toObject(
                        com.example.model.StudyProgressSnapshot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: com.example.model.StudyProgressSnapshot(userId = userId)
                }
            }

    suspend fun saveStudyProgress(
        userId: String,
        progress: com.example.model.StudyProgressSnapshot
    ): Result<Unit> {
        val docPath = "users/$userId/study_progress/default"
        return try {
            val payload = mapOf(
                "userId" to userId,
                "selectedSubjects" to progress.selectedSubjects.distinct().take(12),
                "dailyStudyGoalMinutes" to progress.dailyStudyGoalMinutes.coerceIn(15, 600),
                "reminderEnabled" to progress.reminderEnabled,
                "reminderTimeLabel" to progress.reminderTimeLabel.take(24),
                "completedTopicsCount" to progress.completedTopicsCount.coerceAtLeast(0),
                "quizAveragePercent" to progress.quizAveragePercent.coerceIn(0, 100),
                "activeStudyPlanTitle" to progress.activeStudyPlanTitle.take(120),
                "activeStudyPlanSummary" to progress.activeStudyPlanSummary.take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("study_progress").document("default")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logStudentToolUsage(
        userId: String,
        toolId: String,
        toolName: String,
        category: String,
        creditsUsed: Int
    ): Result<Unit> {
        val docPath = "users/$userId/student_tool_usage"
        return try {
            db.collection("users").document(userId)
                .collection("student_tool_usage")
                .add(
                    mapOf(
                        "userId" to userId,
                        "toolId" to toolId.take(100),
                        "toolName" to toolName.take(150),
                        "category" to category.take(80),
                        "creditsUsed" to creditsUsed.coerceAtLeast(0),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // =========================================================================
    // SECURITY AI SUITE: UID-SCOPED HISTORY, TELEMETRY & REPORTS
    // =========================================================================

    fun observeSecurityHistory(userId: String): Flow<List<com.example.model.SecurityHistoryEntry>> =
        db.collection("users").document(userId).collection("security_history")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    com.example.model.SecurityHistoryEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun saveSecurityHistory(entry: com.example.model.SecurityHistoryEntry): Result<String> {
        val uid = requireUserId()
        val docPath = "users/$uid/security_history"
        return try {
            val docRef = db.collection("users").document(uid).collection("security_history").document()
            val payload = mapOf(
                "userId" to uid,
                "toolId" to entry.toolId.take(100),
                "toolName" to entry.toolName.take(150),
                "category" to entry.category.take(80),
                "executionMode" to entry.executionMode.take(40),
                "redactedInputSummary" to entry.redactedInputSummary.take(450),
                "output" to entry.output.take(195_000),
                "creditsUsed" to entry.creditsUsed.coerceAtLeast(0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSecurityHistory(entryId: String): Result<Unit> {
        val uid = requireUserId()
        val docPath = "users/$uid/security_history/$entryId"
        return try {
            db.collection("users").document(uid).collection("security_history").document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logSecurityToolUsage(
        userId: String,
        toolId: String,
        toolName: String,
        category: String,
        executionMode: String,
        creditsUsed: Int
    ): Result<Unit> {
        val docPath = "users/$userId/security_tool_usage"
        return try {
            db.collection("users").document(userId)
                .collection("security_tool_usage")
                .add(
                    mapOf(
                        "userId" to userId,
                        "toolId" to toolId.take(100),
                        "toolName" to toolName.take(150),
                        "category" to category.take(80),
                        "executionMode" to executionMode.take(40),
                        "creditsUsed" to creditsUsed.coerceAtLeast(0),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSecurityReport(
        title: String,
        category: String,
        summary: String,
        scoreOutOf100: Int
    ): Result<String> {
        val uid = requireUserId()
        val docPath = "users/$uid/security_reports"
        return try {
            val docRef = db.collection("users").document(uid).collection("security_reports").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(150),
                    "category" to category.take(80),
                    "summary" to summary.take(2000),
                    "scoreOutOf100" to scoreOutOf100.coerceIn(0, 100),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // =========================================================================
    // 108+ PREMIUM THEMES & CUSTOM STUDIO — ENTITLEMENT VERIFICATION
    // =========================================================================

    suspend fun applyUserThemeSpec(
        userId: String,
        spec: AerovantThemeSpec,
        hasOwnerClaim: Boolean = false
    ): Result<AerovantThemeSpec> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Account wallet not found."))
            assertApprovedWallet(wallet, hasOwnerClaim)

            val isOwnerMaster = OwnerEntitlementPolicy.hasMasterOwnerAccess(wallet, hasOwnerClaim)
            if (!isOwnerMaster && !ExtendedThemeEntitlementPolicy.isThemeUnlocked(spec, wallet)) {
                val reason = if (spec.isCustom) {
                    "Custom Studio themes require an active Ultra or Ultra Pro subscription."
                } else {
                    "${spec.displayName} is locked. Unlock it via an approved subscription, individual UPI theme purchase, or watching 10 rewarded ads."
                }
                return Result.failure(SecurityException(reason))
            }

            val updates = mutableMapOf<String, Any>(
                "selectedThemeId" to spec.id,
                "themeRevertedOnExpiry" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (spec.isPremium && !spec.isCustom) {
                updates["savedPremiumThemeId"] = spec.id
            }
            docRef.update(updates).await()
            Result.success(spec)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Legacy compatibility wrapper for the 10 flagship themes.
     */
    suspend fun applyUserTheme(userId: String, theme: AerovantPremiumTheme): Result<AerovantPremiumTheme> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val wallet = snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Account wallet not found."))
            assertApprovedWallet(wallet)

            if (!ThemeEntitlementPolicy.isThemeUnlocked(theme, wallet)) {
                return Result.failure(
                    SecurityException(
                        "${theme.displayName} requires an active paid plan or verified unlock."
                    )
                )
            }

            val updates = mutableMapOf<String, Any>(
                "selectedThemeId" to theme.id,
                "themeRevertedOnExpiry" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (theme.isPremium) {
                updates["savedPremiumThemeId"] = theme.id
            }

            docRef.update(updates).await()
            Result.success(theme)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Persists automatic entitlement transitions:
     * - Subscription expiry fallback to Midnight Pro while preserving savedPremiumThemeId.
     * - Valid subscription renewal restoration back to the saved premium theme.
     */
    suspend fun syncThemeEntitlementState(
        userId: String,
        resolution: ThemeEntitlementResolution
    ): Result<Unit> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val updates = mutableMapOf<String, Any>(
                "selectedThemeId" to resolution.effectiveTheme.id,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolution.didFallbackToFree) {
                updates["themeRevertedOnExpiry"] = true
                resolution.savedPremiumTheme?.let { updates["savedPremiumThemeId"] = it.id }
            } else if (resolution.didRestorePremiumTheme) {
                updates["themeRevertedOnExpiry"] = false
                resolution.savedPremiumTheme?.let { updates["savedPremiumThemeId"] = it.id }
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Persists the user's preferred appearance mode (Theme Default / Dark / Light / System).
     */
    suspend fun updateThemeAppearanceMode(
        userId: String,
        mode: AerovantThemeAppearanceMode
    ): Result<Unit> {
        val uid = requireUserId()
        if (uid != userId) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        val docPath = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "themeModeId" to mode.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
