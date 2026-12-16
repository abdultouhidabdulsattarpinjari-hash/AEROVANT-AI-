package com.example.data

import android.util.Log
import com.example.model.DailyMissionType
import com.example.model.ReferralCodeDoc
import com.example.model.ReferralMilestoneSpec
import com.example.model.ReferralRecord
import com.example.model.ReferralRewardsPolicy
import com.example.model.StreakRewardPolicy
import com.example.model.UserWallet
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Real Cloud Firestore repository for AEROVANT Referral Rewards & Daily Missions Center.
 *
 * Security & Integrity:
 * - Always uses the injected named FirebaseFirestore database instance (never default).
 * - Atomic transactions enforce single-claim idempotency for daily missions, referral redemptions,
 *   and referral milestone bonuses.
 * - Multi-user isolation: invitees never mutate an inviter's private user doc; referral lookups read
 *   only the minimal `/referral_codes/{code}` pointer and write immutable `/referral_records/{inviteeUid}`.
 */
class ReferralAndMissionsRepository(
    private val db: FirebaseFirestore
) {
    private val tag = "ReferralMissionsRepo"

    /**
     * Ensures the authenticated user has a unique, persisted `AERO-XXXXXX` personal referral code
     * registered in both `/users/{uid}` and `/referral_codes/{code}`.
     */
    suspend fun ensurePersonalReferralCode(userId: String, displayName: String): Result<String> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Sign in required."))
        return try {
            val userRef = db.collection("users").document(userId)
            val userSnap = userRef.get().await()
            val wallet = userSnap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User profile not initialized yet."))

            val alias = displayName.trim().ifBlank {
                wallet.displayName.trim().ifBlank { "AEROVANT Creator" }
            }.take(50)

            if (ReferralRewardsPolicy.isValidCodeFormat(wallet.referralCode)) {
                val existingCode = ReferralRewardsPolicy.normalizeCode(wallet.referralCode)
                val codeRef = db.collection("referral_codes").document(existingCode)
                val codeSnap = codeRef.get().await()
                if (!codeSnap.exists()) {
                    codeRef.set(
                        mapOf(
                            "code" to existingCode,
                            "ownerUid" to userId,
                            "ownerAlias" to alias,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(existingCode)
            }

            // Generate deterministic code, retrying with salt if collision occurs
            var chosenCode: String? = null
            for (salt in 0..4) {
                val candidate = ReferralRewardsPolicy.generatePersonalCode(userId, salt)
                val codeSnap = db.collection("referral_codes").document(candidate).get().await()
                if (!codeSnap.exists() || codeSnap.getString("ownerUid") == userId) {
                    chosenCode = candidate
                    break
                }
            }
            val finalCode = chosenCode ?: return Result.failure(IllegalStateException("Unable to allocate invite code. Please retry."))

            val batch = db.batch()
            val codeRef = db.collection("referral_codes").document(finalCode)
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                batch.set(
                    codeRef,
                    mapOf(
                        "code" to finalCode,
                        "ownerUid" to userId,
                        "ownerAlias" to alias,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userRef,
                mapOf(
                    "referralCode" to finalCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(finalCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "ensurePersonalReferralCode failed for $userId", e)
            Result.failure(e)
        }
    }

    /**
     * Real-time stream of verified referrals where this user is the inviter.
     * Strictly scoped with `.whereEqualTo("inviterUid", userId)` to align 1:1 with Firestore rules.
     */
    fun observeInviterReferralRecords(userId: String): Flow<List<ReferralRecord>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection("referral_records")
            .whereEqualTo("inviterUid", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "observeInviterReferralRecords error: ${error.message}", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val records = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.createdAt?.seconds ?: 0L } ?: emptyList()
                trySend(records)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Redeems a friend's `AERO-XXXXXX` invite code atomically.
     * Enforces: valid format, existing code, zero self-referral, and strict one-time redemption per account.
     */
    suspend fun redeemReferralCode(
        inviteeUid: String,
        inviteeAlias: String,
        rawCode: String
    ): Result<String> {
        if (inviteeUid.isBlank()) return Result.failure(IllegalArgumentException("Sign in to redeem an invite code."))
        val normalized = ReferralRewardsPolicy.normalizeCode(rawCode)
        if (!ReferralRewardsPolicy.isValidCodeFormat(normalized)) {
            return Result.failure(IllegalArgumentException("Enter a valid invite code in AERO-XXXXXX format."))
        }

        return try {
            val codeSnap = db.collection("referral_codes").document(normalized).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invite code '$normalized' was not found."))
            }
            val codeDoc = codeSnap.toObject(ReferralCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Invite code record is invalid."))

            if (codeDoc.ownerUid.isBlank()) {
                return Result.failure(IllegalStateException("Invite code owner is missing."))
            }
            if (codeDoc.ownerUid == inviteeUid) {
                return Result.failure(IllegalArgumentException("You cannot redeem your own referral code."))
            }

            val cleanInviteeAlias = inviteeAlias.trim().ifBlank { "AEROVANT User" }.take(50)
            val cleanInviterAlias = codeDoc.ownerAlias.trim().ifBlank { "AEROVANT Creator" }.take(50)

            val userRef = db.collection("users").document(inviteeUid)
            val redemptionRef = db.collection("referral_records").document(inviteeUid)
            val txRef = userRef.collection("transactions").document()

            val awarded = db.runTransaction { tx ->
                val existingRedemption = tx.get(redemptionRef)
                if (existingRedemption.exists()) {
                    throw IllegalStateException("You have already redeemed a referral code on this account.")
                }
                val userSnap = tx.get(userRef)
                val wallet = userSnap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("User wallet not ready yet.")

                if (wallet.referredByUid.isNotBlank()) {
                    throw IllegalStateException("A referral invite has already been applied to your account.")
                }

                val isVip = ReferralRewardsPolicy.hasVipUnlimitedTier(wallet)
                val bonusCredits = if (isVip) {
                    ReferralRewardsPolicy.INVITEE_SIGNUP_BONUS_CREDITS * 2
                } else {
                    ReferralRewardsPolicy.INVITEE_SIGNUP_BONUS_CREDITS
                }

                tx.set(
                    redemptionRef,
                    mapOf(
                        "inviteeUid" to inviteeUid,
                        "inviterUid" to codeDoc.ownerUid,
                        "referralCode" to normalized,
                        "inviteeAlias" to cleanInviteeAlias,
                        "inviterAlias" to cleanInviterAlias,
                        "rewardCredits" to bonusCredits,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "referredByUid" to codeDoc.ownerUid,
                        "creditsBalance" to FieldValue.increment(bonusCredits.toLong()),
                        "lifetimeCreditsEarned" to FieldValue.increment(bonusCredits.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to inviteeUid,
                        "amount" to bonusCredits.toLong(),
                        "type" to "REFERRAL_BONUS",
                        "description" to "Redeemed invite code $normalized from $cleanInviterAlias",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                bonusCredits
            }.await()

            Result.success("Invite code $normalized applied! +$awarded bonus AI credits added.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "redeemReferralCode failed for $inviteeUid", e)
            Result.failure(e)
        }
    }

    /**
     * Marks today's "Share Your Invite Code" mission progress as complete in Firestore.
     */
    suspend fun recordInviteSharedToday(userId: String): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Sign in required."))
        return try {
            val today = StreakRewardPolicy.todayDateString()
            val userRef = db.collection("users").document(userId)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val wallet = snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Wallet not found.")

                val sameDay = wallet.dailyMissionDate == today
                val updates = mutableMapOf<String, Any>(
                    "dailyMissionDate" to today,
                    "dailyInviteShared" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!sameDay) {
                    updates["dailyToolsRunCount"] = 0L
                    updates["dailyStudentToolsRunCount"] = 0L
                    updates["claimedMissionIdsToday"] = emptyList<String>()
                }
                tx.update(userRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "recordInviteSharedToday failed", e)
            Result.failure(e)
        }
    }

    /**
     * Atomically verifies completion & single-claim idempotency for a Daily Mission,
     * credits the user's wallet (with 2x VIP boost for Pro & Owner), and logs a transaction.
     */
    suspend fun claimDailyMission(userId: String, missionType: DailyMissionType): Result<String> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Sign in to claim mission rewards."))
        return try {
            val today = StreakRewardPolicy.todayDateString()
            val userRef = db.collection("users").document(userId)
            val txRef = userRef.collection("transactions").document()

            val rewardGranted = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val wallet = snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Wallet not found.")

                val summary = ReferralRewardsPolicy.evaluateDailyMissions(wallet, today)
                val item = summary.items.firstOrNull { it.mission == missionType }
                    ?: throw IllegalStateException("Mission not found.")

                if (!item.isCompleted) {
                    throw IllegalStateException("Complete '${missionType.title}' first to claim this reward.")
                }
                if (item.isClaimed) {
                    throw IllegalStateException("You already claimed '${missionType.title}' today.")
                }

                val sameDay = wallet.dailyMissionDate == today
                val updatedClaimed = if (sameDay) {
                    (wallet.claimedMissionIdsToday + missionType.id).distinct()
                } else {
                    listOf(missionType.id)
                }

                val updates = mutableMapOf<String, Any>(
                    "dailyMissionDate" to today,
                    "claimedMissionIdsToday" to updatedClaimed,
                    "creditsBalance" to FieldValue.increment(item.rewardCredits.toLong()),
                    "lifetimeCreditsEarned" to FieldValue.increment(item.rewardCredits.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!sameDay) {
                    updates["dailyToolsRunCount"] = 0L
                    updates["dailyStudentToolsRunCount"] = 0L
                    updates["dailyInviteShared"] = false
                }

                tx.update(userRef, updates)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to userId,
                        "amount" to item.rewardCredits.toLong(),
                        "type" to "DAILY_MISSION",
                        "description" to "Daily Mission: ${missionType.title}${if (item.isVipBoosted) " (2x VIP Boost)" else ""}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                item.rewardCredits
            }.await()

            Result.success("Mission claimed! +$rewardGranted AI credits added to your wallet.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "claimDailyMission failed for ${missionType.id}", e)
            Result.failure(e)
        }
    }

    /**
     * Atomically claims a referral milestone reward once the user reaches the verified referral threshold.
     */
    suspend fun claimReferralMilestone(
        userId: String,
        milestone: ReferralMilestoneSpec,
        verifiedReferralCount: Int
    ): Result<String> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Sign in required."))
        if (verifiedReferralCount < milestone.requiredReferrals) {
            return Result.failure(
                IllegalArgumentException("Invite ${milestone.requiredReferrals} friends to unlock ${milestone.title}.")
            )
        }

        return try {
            val userRef = db.collection("users").document(userId)
            val txRef = userRef.collection("transactions").document()

            val awarded = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val wallet = snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Wallet not found.")

                if (milestone.id in wallet.claimedReferralMilestoneIds) {
                    throw IllegalStateException("${milestone.title} milestone already claimed.")
                }

                val isVip = ReferralRewardsPolicy.hasVipUnlimitedTier(wallet)
                val bonusCredits = if (isVip) milestone.rewardCredits * 2 else milestone.rewardCredits
                val updatedMilestones = (wallet.claimedReferralMilestoneIds + milestone.id).distinct()

                tx.update(
                    userRef,
                    mapOf(
                        "successfulReferralsCount" to verifiedReferralCount.toLong(),
                        "claimedReferralMilestoneIds" to updatedMilestones,
                        "creditsBalance" to FieldValue.increment(bonusCredits.toLong()),
                        "lifetimeCreditsEarned" to FieldValue.increment(bonusCredits.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to userId,
                        "amount" to bonusCredits.toLong(),
                        "type" to "REFERRAL_MILESTONE",
                        "description" to "Referral Milestone: ${milestone.title} (${milestone.badgeTitle})",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                bonusCredits
            }.await()

            Result.success("${milestone.title} unlocked! +$awarded AI credits added.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "claimReferralMilestone failed for ${milestone.id}", e)
            Result.failure(e)
        }
    }
}
