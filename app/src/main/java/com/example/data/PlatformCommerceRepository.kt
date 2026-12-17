package com.example.data

import com.example.model.AccountApprovalStatus
import com.example.model.AccountDeletionRequest
import com.example.model.AdminBroadcastNotification
import com.example.model.AdminRole
import com.example.model.AerovantThemeSpec
import com.example.model.AuditLogEntry
import com.example.model.ToolLifecycleStatus
import com.example.model.CheckoutItemDraft
import com.example.model.CustomIconRequest
import com.example.model.CustomImportEntitlement
import com.example.model.CustomImportedEmblem
import com.example.model.CustomThemePreset
import com.example.model.ExtendedThemeEntitlementPolicy
import com.example.model.OwnerEntitlementPolicy
import com.example.model.PaymentConfig
import com.example.model.PaymentProductType
import com.example.model.PaymentRequest
import com.example.model.PaymentRequestStatus
import com.example.model.PaymentValidation
import com.example.model.PlatformAdminConfig
import com.example.model.ReferenceImageAsset
import com.example.model.StreakRewardPolicy
import com.example.model.SubscriptionTier
import com.example.model.SupportTicket
import com.example.model.ThemeRewardHistoryEntry
import com.example.model.UserWallet
import com.example.util.AerovantTelemetry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class ThemeRewardProgressResult(
    val unlockedThemeNow: Boolean,
    val themeName: String,
    val adsCompletedInCycle: Int,
    val requiredAdsPerTheme: Int,
    val remainingDailyAds: Int,
    val message: String
)

/**
 * Modular repository for:
 * - Ultra Custom Theme Studio presets
 * - Rewarded Ads Theme Unlocks (10 ads = 1 standard theme, daily cap)
 * - Real Manual UPI Payment Requests & Admin Verification (atomic UTR uniqueness, zero auto-unlock)
 * - App Icon Store ownership & Custom Icon Requests
 * - Account Deletion Requests & privacy-compliant cleanup
 * - Full RBAC Admin Control Center (Users, Roles, Config, Reference Assets, Support, Audit Logs)
 */
class PlatformCommerceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in to continue.")

    // =========================================================================
    // 1. ULTRA CUSTOM THEME STUDIO
    // =========================================================================

    fun observeCustomThemes(userId: String): Flow<List<CustomThemePreset>> =
        db.collection("users").document(userId).collection("custom_themes")
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomThemePreset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun saveCustomThemePreset(
        userId: String,
        preset: CustomThemePreset,
        hasOwnerClaim: Boolean = false
    ): Result<CustomThemePreset> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val walletSnap = db.collection("users").document(uid).get().await()
            val wallet = walletSnap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val isOwnerMaster = OwnerEntitlementPolicy.hasMasterOwnerAccess(wallet, hasOwnerClaim)
            if (!isOwnerMaster && !ExtendedThemeEntitlementPolicy.hasUltraCustomStudioAccess(wallet)) {
                return Result.failure(
                    SecurityException("Custom Theme Studio requires an active Ultra or Ultra Pro subscription.")
                )
            }
            val collection = db.collection("users").document(uid).collection("custom_themes")
            val docRef = if (preset.id.isNotBlank()) collection.document(preset.id) else collection.document()
            val payload = mapOf(
                "userId" to uid,
                "name" to preset.name.trim().ifBlank { "My Custom Theme" }.take(40),
                "primaryHex" to preset.primaryHex,
                "secondaryHex" to preset.secondaryHex,
                "accentHex" to preset.accentHex,
                "backgroundHex" to preset.backgroundHex,
                "cardHex" to preset.cardHex,
                "isDark" to preset.isDark,
                "cardCornerDp" to preset.cardCornerDp.coerceIn(8, 28),
                "surfaceStyleId" to preset.surfaceStyleId,
                "navStyleId" to preset.navStyleId,
                "typographyStyleId" to preset.typographyStyleId,
                "createdAt" to (preset.createdAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload, SetOptions.merge()).await()
            Result.success(preset.copy(id = docRef.id, userId = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("saveCustomThemePreset", e)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomThemePreset(userId: String, presetId: String): Result<Unit> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            db.collection("users").document(uid).collection("custom_themes").document(presetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("deleteCustomThemePreset", e)
            Result.failure(e)
        }
    }

    // =========================================================================
    // 2. REWARDED ADS THEME UNLOCK (10 COMPLETED ADS = 1 STANDARD THEME, MAX 10/DAY)
    // =========================================================================

    fun observeThemeRewardHistory(userId: String): Flow<List<ThemeRewardHistoryEntry>> =
        db.collection("users").document(userId).collection("theme_reward_history")
            .snapshots()
            .map { snap ->
                snap.toObjects(ThemeRewardHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun recordThemeRewardAdCompletion(
        userId: String,
        targetTheme: AerovantThemeSpec,
        config: PlatformAdminConfig
    ): Result<ThemeRewardProgressResult> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        if (!config.rewardedAdsEnabled) {
            return Result.failure(IllegalStateException("Rewarded ad theme unlocks are currently paused by the administrator."))
        }
        if (targetTheme.isCustom || !targetTheme.isPremium) {
            return Result.failure(IllegalArgumentException("Only standard locked themes are eligible for rewarded ad unlocks."))
        }

        val requiredAds = config.rewardedAdsPerTheme.coerceIn(1, 50)
        val dailyCap = config.maxRewardedAdsPerDay.coerceIn(1, 50)
        val today = StreakRewardPolicy.todayDateString()

        return try {
            val userRef = db.collection("users").document(uid)
            val result = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val wallet = snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Account wallet not found.")

                if (ExtendedThemeEntitlementPolicy.isThemeUnlocked(targetTheme, wallet)) {
                    throw IllegalStateException("${targetTheme.displayName} is already unlocked on your account.")
                }

                val watchedToday = if (wallet.lastThemeRewardAdDate == today) {
                    wallet.themeRewardAdsWatchedToday.toInt().coerceAtLeast(0)
                } else {
                    0
                }
                if (watchedToday >= dailyCap) {
                    throw IllegalStateException("Daily limit of $dailyCap rewarded ads reached today. Come back tomorrow!")
                }

                val nextWatchedToday = watchedToday + 1
                val nextProgress = wallet.themeRewardAdsProgress.toInt().coerceAtLeast(0) + 1
                val unlockedNow = nextProgress >= requiredAds
                val remainingDaily = (dailyCap - nextWatchedToday).coerceAtLeast(0)

                val updates = mutableMapOf<String, Any>(
                    "themeRewardAdsWatchedToday" to nextWatchedToday.toLong(),
                    "lastThemeRewardAdDate" to today,
                    "themeRewardAdsProgress" to if (unlockedNow) 0L else nextProgress.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (unlockedNow) {
                    val updatedUnlocked = (wallet.unlockedThemeIds + targetTheme.id).distinct()
                    updates["unlockedThemeIds"] = updatedUnlocked

                    val histRef = userRef.collection("theme_reward_history").document()
                    tx.set(
                        histRef,
                        mapOf(
                            "userId" to uid,
                            "themeId" to targetTheme.id,
                            "themeName" to targetTheme.displayName,
                            "adsCompleted" to requiredAds,
                            "rewardType" to "REWARDED_AD_THEME_UNLOCK",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(userRef, updates)

                ThemeRewardProgressResult(
                    unlockedThemeNow = unlockedNow,
                    themeName = targetTheme.displayName,
                    adsCompletedInCycle = if (unlockedNow) requiredAds else nextProgress,
                    requiredAdsPerTheme = requiredAds,
                    remainingDailyAds = remainingDaily,
                    message = if (unlockedNow) {
                        "${targetTheme.displayName} unlocked via $requiredAds completed rewarded ads!"
                    } else {
                        "Rewarded ad counted ($nextProgress/$requiredAds). ${requiredAds - nextProgress} more to unlock ${targetTheme.displayName}."
                    }
                )
            }.await()
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("recordThemeRewardAdCompletion", e)
            Result.failure(e)
        }
    }

    // =========================================================================
    // 3. PAYMENT CONFIG & REAL MANUAL UPI PAYMENT REQUESTS (NEVER AUTO-UNLOCKS!)
    // =========================================================================

    fun observePaymentConfig(): Flow<PaymentConfig> =
        db.collection("payment_config").document("upi")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PaymentConfig()
                } else {
                    PaymentConfig()
                }
            }
            .catch { emit(PaymentConfig()) }

    suspend fun updatePaymentConfig(
        config: PaymentConfig,
        actorUid: String,
        actorRole: AdminRole
    ): Result<Unit> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required to update payment configuration."))
        }
        val cleanUpi = config.upiId.trim()
        if (cleanUpi.isNotBlank() && !PaymentValidation.isValidUpiId(cleanUpi)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID format (e.g. merchant@bank)."))
        }
        return try {
            db.collection("payment_config").document("upi").set(
                mapOf(
                    "upiId" to cleanUpi,
                    "merchantDisplayName" to config.merchantDisplayName.trim().ifBlank { "AEROVANT AI Tools" },
                    "upiInstructions" to config.upiInstructions.trim(),
                    "playBillingEnabled" to config.playBillingEnabled,
                    "manualUpiEnabled" to config.manualUpiEnabled,
                    "refundHelpText" to config.refundHelpText.trim(),
                    "supportEmail" to config.supportEmail.trim(),
                    "individualThemePriceInr" to config.individualThemePriceInr.coerceIn(9, 999),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "UPDATE_PAYMENT_CONFIG",
                targetId = "payment_config/upi",
                details = "Updated merchant UPI settings (manualUpiEnabled=${config.manualUpiEnabled})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("updatePaymentConfig", e)
            Result.failure(e)
        }
    }

    /**
     * Submits a real manual UPI payment verification request.
     * STRICT RULE: Always writes status = "PENDING" and NEVER activates any subscription,
     * theme, or icon entitlement until verified and approved by an authorized Admin/Owner.
     */
    suspend fun submitPaymentRequest(
        userId: String,
        userEmail: String,
        draft: CheckoutItemDraft,
        orderId: String,
        upiIdUsed: String,
        rawUtr: String,
        paymentDateTime: String,
        screenshotUri: String = "",
        notes: String = ""
    ): Result<PaymentRequest> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))

        val normalizedUtr = PaymentValidation.normalizeUtr(rawUtr)
        if (!PaymentValidation.isValidUtr(normalizedUtr)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid 10–30 character alphanumeric UTR / UPI Transaction Reference ID.")
            )
        }
        if (draft.amountInr <= 0) {
            return Result.failure(IllegalArgumentException("Invalid payment amount."))
        }

        return try {
            val buyerSnap = db.collection("users").document(uid).get().await()
            val buyerWallet = buyerSnap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (buyerWallet == null || (!buyerWallet.isOwner && AccountApprovalStatus.fromId(buyerWallet.accountStatus) != AccountApprovalStatus.APPROVED)) {
                return Result.failure(
                    SecurityException("Account approval is required before submitting payment requests.")
                )
            }
            val docRef = db.collection("payment_requests").document()
            val paymentRequestId = "PAY-${docRef.id.take(8).uppercase()}"
            val payload = mapOf(
                "paymentRequestId" to paymentRequestId,
                "orderId" to orderId.trim().ifBlank { PaymentValidation.generateOrderId() },
                "userId" to uid,
                "userEmail" to userEmail.take(200),
                "productType" to draft.productType.id,
                "productId" to draft.productId.take(100),
                "productName" to draft.productName.take(160),
                "planId" to draft.planId.take(50),
                "amountInr" to draft.amountInr,
                "paymentMethod" to "UPI_MANUAL_VERIFICATION",
                "upiIdUsed" to upiIdUsed.trim().take(120),
                "utr" to normalizedUtr,
                "paymentDateTime" to paymentDateTime.trim().take(60),
                "screenshotUri" to screenshotUri.take(1000),
                "status" to PaymentRequestStatus.PENDING.id,
                "rejectionReason" to "",
                "moreInfoMessage" to "",
                "approvedBy" to "",
                "approvedAtMs" to 0L,
                "receiptNumber" to "",
                "notes" to notes.trim().take(400),
                "submittedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                PaymentRequest(
                    id = docRef.id,
                    paymentRequestId = paymentRequestId,
                    orderId = orderId,
                    userId = uid,
                    userEmail = userEmail,
                    productType = draft.productType.id,
                    productId = draft.productId,
                    productName = draft.productName,
                    planId = draft.planId,
                    amountInr = draft.amountInr,
                    upiIdUsed = upiIdUsed,
                    utr = normalizedUtr,
                    paymentDateTime = paymentDateTime,
                    screenshotUri = screenshotUri,
                    status = PaymentRequestStatus.PENDING.id,
                    notes = notes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("submitPaymentRequest", e)
            Result.failure(e)
        }
    }

    fun observeUserPaymentRequests(userId: String): Flow<List<PaymentRequest>> =
        db.collection("payment_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.submittedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeAllPaymentRequests(): Flow<List<PaymentRequest>> =
        db.collection("payment_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.submittedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    /**
     * Atomically verifies & approves a PENDING payment request:
     * 1. Rejects duplicate approvals (status must be PENDING or MORE_INFO_REQUIRED)
     * 2. Reserves `used_utrs/{normalizedUtr}` atomically so no UTR can be reused across purchases
     * 3. Unlocks ONLY the exact purchased product (Subscription / ₹9 One-Day 24h / Single Theme / Single Icon / Custom Service)
     * 4. Records approving admin UID, timestamp, receipt number & immutable audit log
     */
    suspend fun approvePaymentRequest(
        request: PaymentRequest,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Only authorized Administrators or Owner Master can approve payments."))
        }
        val normalizedUtr = PaymentValidation.normalizeUtr(request.utr)
        if (!PaymentValidation.isValidUtr(normalizedUtr)) {
            return Result.failure(IllegalArgumentException("Cannot approve payment: invalid UTR format."))
        }

        val nowMs = System.currentTimeMillis()
        val receiptNo = "RCP-${request.orderId.takeLast(6)}-${(nowMs % 10000L).toString().padStart(4, '0')}"

        return try {
            val reqRef = db.collection("payment_requests").document(request.id)
            val utrRef = db.collection("used_utrs").document(normalizedUtr)
            val userRef = db.collection("users").document(request.userId)
            val auditRef = db.collection("audit_logs").document()

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val liveReq = reqSnap.toObject(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Payment request not found.")
                val currentStatus = PaymentRequestStatus.fromId(liveReq.status)
                if (currentStatus == PaymentRequestStatus.APPROVED) {
                    throw IllegalStateException("Duplicate approval prevented: this payment request is already APPROVED.")
                }
                if (currentStatus != PaymentRequestStatus.PENDING &&
                    currentStatus != PaymentRequestStatus.MORE_INFO_REQUIRED &&
                    currentStatus != PaymentRequestStatus.PROCESSING
                ) {
                    throw IllegalStateException("Cannot approve request in status ${currentStatus.id}.")
                }

                val utrSnap = tx.get(utrRef)
                if (utrSnap.exists()) {
                    throw IllegalStateException("Duplicate UTR detected ($normalizedUtr). This transaction reference was already used for another approved purchase.")
                }

                val userSnap = tx.get(userRef)
                val wallet = userSnap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Target user wallet (${liveReq.userId}) not found.")

                // 1. Reserve UTR atomically
                tx.set(
                    utrRef,
                    mapOf(
                        "utr" to normalizedUtr,
                        "paymentRequestId" to liveReq.paymentRequestId,
                        "orderId" to liveReq.orderId,
                        "userId" to liveReq.userId,
                        "approvedBy" to actorUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                // 2. Activate ONLY the exact purchased product
                val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                val productType = PaymentProductType.fromId(liveReq.productType)
                when (productType) {
                    PaymentProductType.SUBSCRIPTION -> {
                        val tier = SubscriptionTier.fromId(liveReq.planId.ifBlank { liveReq.productId })
                        val durationMs = tier.durationHours.toLong().coerceAtLeast(24L) * 3_600_000L
                        val expiresAtMs = nowMs + durationMs
                        userUpdates["planId"] = tier.id
                        userUpdates["subscriptionExpiresAtMs"] = expiresAtMs
                        userUpdates["creditsBalance"] = FieldValue.increment(tier.monthlyCredits.toLong())
                        userUpdates["lifetimeCreditsEarned"] = FieldValue.increment(tier.monthlyCredits.toLong())
                    }
                    PaymentProductType.THEME -> {
                        // Unlock ONLY this specific theme — never unlock full Pro collection
                        val updatedThemes = (wallet.unlockedThemeIds + liveReq.productId).distinct()
                        userUpdates["unlockedThemeIds"] = updatedThemes
                    }
                    PaymentProductType.APP_ICON -> {
                        // Unlock ONLY this specific icon
                        val updatedIcons = (wallet.ownedIconIds + liveReq.productId).distinct()
                        userUpdates["ownedIconIds"] = updatedIcons
                    }
                    PaymentProductType.CUSTOM_ICON, PaymentProductType.CUSTOM_IMPORT -> {
                        // Immediately unlock Custom Import entitlement on user wallet & in subcollection
                        userUpdates["hasCustomImportAccess"] = true
                        userUpdates["customImportUnlockedAtMs"] = nowMs

                        val entitlementRef = userRef.collection("entitlements").document("custom_import")
                        tx.set(
                            entitlementRef,
                            mapOf(
                                "active" to true,
                                "productId" to "custom_import",
                                "productName" to liveReq.productName,
                                "paymentStatus" to PaymentRequestStatus.APPROVED.id,
                                "orderId" to liveReq.orderId,
                                "paymentRequestId" to liveReq.paymentRequestId,
                                "amountInr" to liveReq.amountInr,
                                "userId" to liveReq.userId,
                                "userEmail" to liveReq.userEmail,
                                "approvedBy" to actorUid,
                                "activatedAt" to FieldValue.serverTimestamp(),
                                "activatedAtMs" to nowMs,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                tx.update(userRef, userUpdates)

                // 3. Mark payment request APPROVED
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to PaymentRequestStatus.APPROVED.id,
                        "approvedBy" to actorUid,
                        "approvedAtMs" to nowMs,
                        "receiptNumber" to receiptNo,
                        "rejectionReason" to "",
                        "moreInfoMessage" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // 4. Write immutable audit log
                tx.set(
                    auditRef,
                    mapOf(
                        "actorUid" to actorUid,
                        "actorRole" to actorRole.id,
                        "action" to "APPROVE_PAYMENT",
                        "targetId" to liveReq.paymentRequestId,
                        "details" to "Approved ${productType.id} (${liveReq.productName}, ₹${liveReq.amountInr}) for user ${liveReq.userId}; UTR=$normalizedUtr; Receipt=$receiptNo",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success("Payment ${request.paymentRequestId} approved! Receipt $receiptNo issued and entitlement activated.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("approvePaymentRequest", e)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        request: PaymentRequest,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required."))
        }
        val cleanReason = reason.trim()
        if (cleanReason.length < 4) {
            return Result.failure(IllegalArgumentException("Please enter a clear rejection reason for the user."))
        }
        return try {
            db.collection("payment_requests").document(request.id).update(
                mapOf(
                    "status" to PaymentRequestStatus.REJECTED.id,
                    "rejectionReason" to cleanReason.take(300),
                    "approvedBy" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "REJECT_PAYMENT",
                targetId = request.paymentRequestId,
                details = "Rejected ₹${request.amountInr} (${request.productName}) for ${request.userId}. Reason: $cleanReason"
            )
            Result.success("Payment ${request.paymentRequestId} rejected. Product remains locked.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("rejectPaymentRequest", e)
            Result.failure(e)
        }
    }

    suspend fun requestMorePaymentInfo(
        request: PaymentRequest,
        message: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required."))
        }
        val cleanMsg = message.trim()
        if (cleanMsg.length < 4) {
            return Result.failure(IllegalArgumentException("Enter the details you need from the user."))
        }
        return try {
            db.collection("payment_requests").document(request.id).update(
                mapOf(
                    "status" to PaymentRequestStatus.MORE_INFO_REQUIRED.id,
                    "moreInfoMessage" to cleanMsg.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "REQUEST_MORE_PAYMENT_INFO",
                targetId = request.paymentRequestId,
                details = "Requested more info for ${request.paymentRequestId}: $cleanMsg"
            )
            Result.success("Marked ${request.paymentRequestId} as More Info Required.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("requestMorePaymentInfo", e)
            Result.failure(e)
        }
    }

    suspend fun markPaymentRefunded(
        request: PaymentRequest,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required."))
        }
        return try {
            db.collection("payment_requests").document(request.id).update(
                mapOf(
                    "status" to PaymentRequestStatus.REFUNDED.id,
                    "rejectionReason" to reason.trim().ifBlank { "Refund processed by administrator." }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "MARK_PAYMENT_REFUNDED",
                targetId = request.paymentRequestId,
                details = "Marked ${request.paymentRequestId} REFUNDED: $reason"
            )
            Result.success("Payment ${request.paymentRequestId} marked REFUNDED.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("markPaymentRefunded", e)
            Result.failure(e)
        }
    }

    // =========================================================================
    // 4. APP ICON STORE & CUSTOM ICON REQUESTS
    // =========================================================================

    suspend fun applyOwnedAppIcon(
        userId: String,
        iconId: String,
        hasOwnerClaim: Boolean = false
    ): Result<String> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val wallet = snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Account wallet not found."))

            if (!OwnerEntitlementPolicy.isIconUnlocked(iconId, wallet, hasOwnerClaim)) {
                return Result.failure(
                    SecurityException("Purchase and verify this App Icon before applying it.")
                )
            }
            userRef.update(
                mapOf(
                    "selectedIconId" to iconId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(iconId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("applyOwnedAppIcon", e)
            Result.failure(e)
        }
    }

    suspend fun saveCustomIconRequest(userId: String, request: CustomIconRequest): Result<String> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val docRef = db.collection("users").document(uid).collection("custom_icon_requests").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "serviceType" to request.serviceType,
                    "conceptName" to request.conceptName.trim().take(80),
                    "shapeId" to request.shapeId,
                    "primaryColorHex" to request.primaryColorHex,
                    "accentColorHex" to request.accentColorHex,
                    "backgroundColorHex" to request.backgroundColorHex,
                    "userArtworkUri" to request.userArtworkUri.take(1000),
                    "ownershipConfirmed" to request.ownershipConfirmed,
                    "notes" to request.notes.trim().take(500),
                    "paymentRequestId" to request.paymentRequestId,
                    "status" to "PENDING_PAYMENT_AND_REVIEW",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("saveCustomIconRequest", e)
            Result.failure(e)
        }
    }

    // =========================================================================
    // 4B. CUSTOM IMPORT ENTITLEMENTS & RECONCILIATION
    // =========================================================================

    fun observeCustomImportEntitlement(userId: String): Flow<CustomImportEntitlement?> =
        db.collection("users").document(userId)
            .collection("entitlements").document("custom_import")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(CustomImportEntitlement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { emit(null) }

    suspend fun reconcileCustomImportEntitlements(actorUid: String, actorRole: AdminRole): Result<Int> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Unauthorized: Only Admins can reconcile entitlements."))
        }
        return try {
            val approvedRequestsSnap = db.collection("payment_requests")
                .whereEqualTo("productType", PaymentProductType.CUSTOM_IMPORT.id)
                .whereEqualTo("status", PaymentRequestStatus.APPROVED.id)
                .get()
                .await()

            var reconciledCount = 0
            val nowMs = System.currentTimeMillis()

            for (doc in approvedRequestsSnap.documents) {
                val req = doc.toObject(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                val targetUid = req.userId
                if (targetUid.isBlank()) continue

                val userRef = db.collection("users").document(targetUid)
                val entRef = userRef.collection("entitlements").document("custom_import")
                val entSnap = entRef.get().await()

                if (!entSnap.exists() || entSnap.getBoolean("active") != true) {
                    val batch = db.batch()
                    batch.update(userRef, mapOf(
                        "hasCustomImportAccess" to true,
                        "customImportUnlockedAtMs" to (req.approvedAtMs.takeIf { it > 0 } ?: nowMs),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    batch.set(entRef, mapOf(
                        "active" to true,
                        "productId" to "custom_import",
                        "productName" to req.productName,
                        "paymentStatus" to PaymentRequestStatus.APPROVED.id,
                        "orderId" to req.orderId,
                        "paymentRequestId" to req.paymentRequestId,
                        "amountInr" to req.amountInr,
                        "userId" to targetUid,
                        "userEmail" to req.userEmail,
                        "approvedBy" to (req.approvedBy.ifBlank { actorUid }),
                        "activatedAt" to FieldValue.serverTimestamp(),
                        "activatedAtMs" to (req.approvedAtMs.takeIf { it > 0 } ?: nowMs),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ), SetOptions.merge())
                    batch.commit().await()
                    reconciledCount++
                }
            }
            Result.success(reconciledCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("reconcileCustomImportEntitlements", e)
            Result.failure(e)
        }
    }

    suspend fun saveCustomImportedEmblem(userId: String, emblem: CustomImportedEmblem): Result<String> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val docRef = if (emblem.id.isNotBlank()) {
                db.collection("users").document(uid).collection("custom_emblems").document(emblem.id)
            } else {
                db.collection("users").document(uid).collection("custom_emblems").document()
            }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to emblem.name.trim().take(80),
                "sourceUri" to emblem.sourceUri.take(1000),
                "localFilePath" to emblem.localFilePath.take(500),
                "mimeType" to emblem.mimeType,
                "format" to emblem.format,
                "width" to emblem.width,
                "height" to emblem.height,
                "sizeBytes" to emblem.sizeBytes,
                "backgroundColorHex" to emblem.backgroundColorHex,
                "foregroundTintHex" to emblem.foregroundTintHex,
                "preserveTransparency" to emblem.preserveTransparency,
                "scaleFactor" to emblem.scaleFactor,
                "offsetX" to emblem.offsetX,
                "offsetY" to emblem.offsetY,
                "previewBase64" to emblem.previewBase64.take(15000),
                "isActiveLauncherTarget" to emblem.isActiveLauncherTarget,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existingSnap = docRef.get().await()
            if (!existingSnap.exists() || !existingSnap.contains("createdAt")) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            docRef.set(payload, SetOptions.merge()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("saveCustomImportedEmblem", e)
            Result.failure(e)
        }
    }

    suspend fun setActiveCustomEmblem(userId: String, activeEmblemId: String): Result<Unit> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val collectionRef = db.collection("users").document(uid).collection("custom_emblems")
            val allEmblems = collectionRef.get().await()
            db.runBatch { batch ->
                for (doc in allEmblems.documents) {
                    val isTarget = doc.id == activeEmblemId
                    batch.update(doc.reference, mapOf(
                        "isActiveLauncherTarget" to isTarget,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("setActiveCustomEmblem", e)
            Result.failure(e)
        }
    }

    fun observeCustomImportedEmblems(userId: String): Flow<List<CustomImportedEmblem>> =
        db.collection("users").document(userId)
            .collection("custom_emblems")
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomImportedEmblem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun deleteCustomImportedEmblem(userId: String, emblemId: String): Result<Unit> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            db.collection("users").document(uid).collection("custom_emblems").document(emblemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("deleteCustomImportedEmblem", e)
            Result.failure(e)
        }
    }

    // =========================================================================
    // 5. ACCOUNT DELETION (WITH STATUTORY FINANCIAL RETENTION PRESERVATION)
    // =========================================================================

    fun observeUserDeletionRequests(userId: String): Flow<List<AccountDeletionRequest>> =
        db.collection("account_deletion_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AccountDeletionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.requestedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeAllDeletionRequests(): Flow<List<AccountDeletionRequest>> =
        db.collection("account_deletion_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(AccountDeletionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.requestedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    /**
     * Submits an account deletion request and cleans up eligible personal profile,
     * preferences, saved custom themes, workspace, and study history while preserving
     * statutory financial/payment records in `payment_requests` as required by law.
     */
    suspend fun submitAccountDeletionRequest(
        userId: String,
        userEmail: String,
        reason: String
    ): Result<AccountDeletionRequest> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val reqRef = db.collection("account_deletion_requests").document()
            val supportRef = "DEL-${reqRef.id.take(8).uppercase()}"
            val retentionNote = "Personal profile, saved themes & eligible creations queued/deleted. Statutory payment/invoice records are preserved anonymized as required by law."
            reqRef.set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to userEmail.take(200),
                    "reason" to reason.trim().ifBlank { "User requested permanent account deletion" }.take(400),
                    "status" to "PROCESSING",
                    "retentionNote" to retentionNote,
                    "supportReference" to supportRef,
                    "processedBy" to "SELF_SERVICE",
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Clean up eligible personal subcollections (custom_themes, student_prefs, student_history, workspace)
            val userDocRef = db.collection("users").document(uid)
            val subcollections = listOf("custom_themes", "student_prefs", "student_history", "workspace")
            for (sub in subcollections) {
                runCatching {
                    val docs = userDocRef.collection(sub).limit(100).get().await()
                    val batch = db.batch()
                    docs.documents.forEach { batch.delete(it.reference) }
                    if (!docs.isEmpty) batch.commit().await()
                }
            }
            // Delete the primary personal profile doc (transactions/payment_requests remain for legal accounting retention)
            runCatching { userDocRef.delete().await() }

            Result.success(
                AccountDeletionRequest(
                    id = reqRef.id,
                    userId = uid,
                    userEmail = userEmail,
                    reason = reason,
                    status = "PROCESSING",
                    retentionNote = retentionNote,
                    supportReference = supportRef
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("submitAccountDeletionRequest", e)
            Result.failure(e)
        }
    }

    suspend fun updateDeletionRequestStatus(
        requestId: String,
        newStatus: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<Unit> {
        if (!actorRole.canManageUsers()) {
            return Result.failure(SecurityException("Administrator permission required."))
        }
        return try {
            db.collection("account_deletion_requests").document(requestId).update(
                mapOf(
                    "status" to newStatus,
                    "processedBy" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "UPDATE_DELETION_STATUS",
                targetId = requestId,
                details = "Set deletion request $requestId status to $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // 6. FULL ADMIN CONTROL CENTER (CONFIG, USERS, ROLES, ASSETS, SUPPORT, AUDIT)
    // =========================================================================

    fun observePlatformAdminConfig(): Flow<PlatformAdminConfig> =
        db.collection("admin_config").document("platform")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(PlatformAdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformAdminConfig()
                } else {
                    PlatformAdminConfig()
                }
            }
            .catch { emit(PlatformAdminConfig()) }

    suspend fun fetchPlatformAdminConfigOnce(): Result<PlatformAdminConfig> {
        return try {
            val snap = db.collection("admin_config").document("platform").get().await()
            val config = if (snap.exists()) {
                snap.toObject(PlatformAdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlatformAdminConfig()
            } else {
                PlatformAdminConfig()
            }
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("fetchPlatformAdminConfigOnce", e)
            Result.failure(e)
        }
    }

    suspend fun updatePlatformAdminConfig(
        config: PlatformAdminConfig,
        actorUid: String,
        actorRole: AdminRole
    ): Result<Unit> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required."))
        }
        return try {
            db.collection("admin_config").document("platform").set(
                mapOf(
                    "rewardedAdsPerTheme" to config.rewardedAdsPerTheme.coerceIn(1, 50),
                    "maxRewardedAdsPerDay" to config.maxRewardedAdsPerDay.coerceIn(1, 50),
                    "rewardedAdsEnabled" to config.rewardedAdsEnabled,
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.trim().take(300),
                    "announcementBanner" to config.announcementBanner.trim().take(240),
                    "minAppVersion" to config.minAppVersion.trim().take(24),
                    "latestAppVersion" to config.latestAppVersion.trim().take(24),
                    "guestModeEnabled" to config.guestModeEnabled,
                    "customThemeStudioEnabled" to config.customThemeStudioEnabled,
                    "iconStoreEnabled" to config.iconStoreEnabled,
                    "requireNewUserApproval" to config.requireNewUserApproval,
                    "officialLaunchYear" to config.officialLaunchYear.coerceIn(2027, 2035),
                    "officialLaunchDate" to config.officialLaunchDate.trim().ifBlank { "2 December 2027" }.take(60),
                    "betaReleaseDate" to config.betaReleaseDate.trim().ifBlank { "November 2027" }.take(60),
                    "comingSoonAnnouncement" to config.comingSoonAnnouncement.trim().take(360),
                    "publicReleaseAnnouncement" to config.publicReleaseAnnouncement.trim().take(300),
                    "toolStatusOverrides" to config.toolStatusOverrides,
                    "disabledCoreToolIds" to config.disabledCoreToolIds.distinct().take(200),
                    "disabledStudentToolIds" to config.disabledStudentToolIds.distinct().take(120),
                    "disabledSecurityToolIds" to config.disabledSecurityToolIds.distinct().take(120),
                    "disabledThemeIds" to config.disabledThemeIds.distinct().take(200),
                    "disabledIconIds" to config.disabledIconIds.distinct().take(100),
                    "disabledProviderIds" to config.disabledProviderIds.distinct().take(30),
                    "announcementActive" to config.announcementActive,
                    "adminSessionTimeoutMinutes" to config.adminSessionTimeoutMinutes.coerceIn(5, 60),
                    "adPlacementsNote" to config.adPlacementsNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "UPDATE_PLATFORM_CONFIG",
                targetId = "admin_config/platform",
                details = "Updated platform/launch config (launchDate=${config.officialLaunchDate}, maintenance=${config.maintenanceMode}, adsPerTheme=${config.rewardedAdsPerTheme}, maxAdsDay=${config.maxRewardedAdsPerDay})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserWallet>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    /**
     * Admin account approval & moderation workflow:
     * Approve, Reject (with reason), Request More Info, Suspend, or Reinstate regular users.
     * Verified Owner Master accounts are permanently protected and can NEVER be rejected or suspended.
     */
    suspend fun updateUserAccountStatus(
        targetUser: UserWallet,
        newStatus: AccountApprovalStatus,
        reason: String,
        actorUid: String,
        actorRole: AdminRole,
        isRestore: Boolean = false
    ): Result<String> {
        if (!actorRole.canManageUsers()) {
            return Result.failure(SecurityException("Administrator permission required to manage user approvals."))
        }
        if (targetUser.isOwner || targetUser.role.equals("owner", ignoreCase = true)) {
            return Result.failure(SecurityException("Owner Master account has permanent approval and cannot be modified, rejected, or suspended."))
        }
        if ((newStatus == AccountApprovalStatus.REJECTED ||
                newStatus == AccountApprovalStatus.SUSPENDED ||
                newStatus == AccountApprovalStatus.MORE_INFORMATION_REQUIRED) &&
            reason.trim().length < 4
        ) {
            return Result.failure(IllegalArgumentException("Please enter a clear reason for ${newStatus.label}."))
        }
        return try {
            val normalizedReason = if (newStatus == AccountApprovalStatus.APPROVED) "" else reason.trim().take(300)
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "accountStatus" to newStatus.id,
                    "accountStatusReason" to normalizedReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val auditAction = when {
                isRestore -> "RESTORE_USER_ACCOUNT"
                newStatus == AccountApprovalStatus.APPROVED -> "APPROVE_USER_ACCOUNT"
                else -> "UPDATE_ACCOUNT_STATUS"
            }
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = auditAction,
                targetId = targetUser.userId,
                details = "Set user ${targetUser.userId} status to ${newStatus.id}. Note: ${reason.trim().ifBlank { if (isRestore) "Restored to APPROVED" else "Approved" }}"
            )
            val verb = if (isRestore) "restored to" else "updated to"
            Result.success("User ${targetUser.displayName.ifBlank { targetUser.email }} $verb ${newStatus.label}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateComingSoonToolStatus(
        toolId: String,
        newStatus: ToolLifecycleStatus,
        currentConfig: PlatformAdminConfig,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canManageContent()) {
            return Result.failure(SecurityException("Content Manager, Admin, or Owner permission required."))
        }
        return try {
            val updated = currentConfig.toolStatusOverrides.toMutableMap()
            updated[toolId] = newStatus.id
            db.collection("admin_config").document("platform").set(
                mapOf(
                    "toolStatusOverrides" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "UPDATE_TOOL_STATUS",
                targetId = toolId,
                details = "Changed tool '$toolId' status to ${newStatus.label} (2027 roadmap)"
            )
            Result.success("Tool status updated to ${newStatus.label}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitUserRegistrationDetails(
        userId: String,
        fullName: String,
        mobileNumber: String,
        loginMethod: String,
        termsAccepted: Boolean
    ): Result<Unit> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to fullName.trim().take(100),
                    "phoneNumber" to mobileNumber.trim().take(30),
                    "loginMethod" to loginMethod.trim().take(30),
                    "termsAccepted" to termsAccepted,
                    "lastLoginAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Strictly Owner-Master-only staff role assignment.
     * Ordinary Admins cannot elevate or demote roles, and NO action can revoke Owner status.
     */
    suspend fun updateUserRoleAsOwner(
        targetUser: UserWallet,
        newRole: AdminRole,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canManageRolesAndOwnerSettings()) {
            return Result.failure(SecurityException("Only the verified Owner Master account can assign or revoke Admin/Staff roles."))
        }
        if (targetUser.isOwner || targetUser.role.equals("owner", ignoreCase = true)) {
            return Result.failure(SecurityException("Owner Master status is permanent and protected against modification."))
        }
        if (newRole == AdminRole.OWNER) {
            return Result.failure(SecurityException("Owner Master identity is managed exclusively through the private server-side allowlist."))
        }
        return try {
            val batch = db.batch()
            val userRef = db.collection("users").document(targetUser.userId)
            batch.update(
                userRef,
                mapOf(
                    "role" to newRole.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val adminRef = db.collection("admins").document(targetUser.userId)
            batch.set(
                adminRef,
                mapOf(
                    "uid" to targetUser.userId,
                    "role" to newRole.id,
                    "active" to (newRole != AdminRole.USER),
                    "assignedByUid" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.commit().await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "ASSIGN_STAFF_ROLE",
                targetId = targetUser.userId,
                details = "Updated role of user ${targetUser.userId} to ${newRole.id}"
            )
            Result.success("Assigned ${newRole.label} role successfully.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeReferenceAssets(): Flow<List<ReferenceImageAsset>> =
        db.collection("reference_assets")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferenceImageAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { emit(emptyList()) }

    suspend fun upsertReferenceAsset(
        asset: ReferenceImageAsset,
        actorUid: String,
        actorRole: AdminRole
    ): Result<Unit> {
        if (!actorRole.canManageContent()) {
            return Result.failure(SecurityException("Content Manager or Admin permission required."))
        }
        return try {
            val docId = asset.id.ifBlank { "ref_custom_${System.currentTimeMillis()}" }
            db.collection("reference_assets").document(docId).set(
                mapOf(
                    "assetName" to asset.assetName.take(140),
                    "collection" to asset.collection.take(80),
                    "licenseStatus" to asset.licenseStatus.take(80),
                    "sourceInfo" to asset.sourceInfo.take(300),
                    "resolution" to asset.resolution.take(60),
                    "createdDate" to asset.createdDate.take(30),
                    "usagePermissions" to asset.usagePermissions.take(300),
                    "approvedForPublish" to asset.approvedForPublish
                ),
                SetOptions.merge()
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "UPDATE_REFERENCE_ASSET",
                targetId = docId,
                details = "Asset '${asset.assetName}' approvedForPublish=${asset.approvedForPublish}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeSupportTickets(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun submitSupportTicket(
        userId: String,
        userEmail: String,
        subject: String,
        message: String,
        category: String = "BILLING"
    ): Result<String> {
        val uid = requireUid()
        if (uid != userId) return Result.failure(SecurityException("Authenticated user mismatch."))
        return try {
            val ref = db.collection("support_tickets").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to userEmail.take(200),
                    "subject" to subject.trim().take(160),
                    "message" to message.trim().take(1200),
                    "category" to category.take(40),
                    "status" to "OPEN",
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(
        ticketId: String,
        reply: String,
        status: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<Unit> {
        if (!actorRole.canManageSupport()) {
            return Result.failure(SecurityException("Support or Admin role required."))
        }
        return try {
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "adminReply" to reply.trim().take(1000),
                    "status" to status
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "REPLY_SUPPORT_TICKET",
                targetId = ticketId,
                details = "Ticket $ticketId updated to $status"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun writeAuditLog(
        actorUid: String,
        actorRole: String,
        action: String,
        targetId: String,
        details: String
    ) {
        runCatching {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorRole" to actorRole,
                    "action" to action.take(80),
                    "targetId" to targetId.take(120),
                    "details" to details.take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // =========================================================================
    // 7. INTEGRATED ADMIN PANEL BACKEND OPERATIONS (CREDITS, PLANS, CATALOGS, NOTIFICATIONS)
    // =========================================================================

    /**
     * Server-verified role lookup against protected Firestore registries (/owners, /admins, /users).
     * Combined with forced Firebase Auth ID token claims during Secure Admin Login.
     */
    suspend fun verifyServerStaffRoleForUid(uid: String, claims: VerifiedAuthClaims): AdminRole {
        if (uid.isBlank()) return AdminRole.USER
        if (claims.isOwner || claims.role.equals("owner", ignoreCase = true)) return AdminRole.OWNER
        return try {
            val ownerDoc = runCatching { db.collection("owners").document(uid).get().await() }.getOrNull()
            if (ownerDoc?.exists() == true && ownerDoc.getBoolean("active") == true) return AdminRole.OWNER

            val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val wallet = userSnap?.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (wallet?.isOwner == true || wallet?.role.equals("owner", ignoreCase = true)) {
                return AdminRole.OWNER
            }

            // Non-owner staff MUST be explicitly APPROVED before gaining Admin Panel access.
            if (wallet == null || AccountApprovalStatus.fromId(wallet.accountStatus) != AccountApprovalStatus.APPROVED) {
                return AdminRole.USER
            }

            val adminDoc = runCatching { db.collection("admins").document(uid).get().await() }.getOrNull()
            val adminDocActive = adminDoc?.getBoolean("active") != false
            val adminDocRole = adminDoc?.getString("role")
            if (adminDoc?.exists() == true && adminDocActive && !adminDocRole.isNullOrBlank()) {
                val parsed = AdminRole.fromId(adminDocRole)
                if (parsed.canAccessAdminPanel() && parsed != AdminRole.OWNER) return parsed
            }

            OwnerEntitlementPolicy.resolveRole(wallet, claims.isOwner, claims.role)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AdminRole.USER
        }
    }

    /**
     * Real Firestore credit grant/deduction by authorized Admin/Owner with mandatory audit reason.
     */
    suspend fun adjustUserCreditsAsAdmin(
        targetUser: UserWallet,
        deltaCredits: Int,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canManageUsers()) {
            return Result.failure(SecurityException("Administrator permission required to adjust user credits."))
        }
        if (targetUser.isOwner || targetUser.role.equals("owner", ignoreCase = true)) {
            return Result.failure(SecurityException("Owner Master account has permanent unlimited credits."))
        }
        if (deltaCredits == 0 || deltaCredits !in -100_000..100_000) {
            return Result.failure(IllegalArgumentException("Credit adjustment must be a non-zero integer within ±100,000."))
        }
        if (reason.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Please enter a clear audit reason (min 4 characters)."))
        }
        return try {
            val userRef = db.collection("users").document(targetUser.userId)
            val newBalance = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val current = (snap.getLong("creditsBalance") ?: 0L).toInt()
                val lifetime = (snap.getLong("lifetimeCreditsEarned") ?: 0L).toInt()
                val updatedBalance = (current + deltaCredits).coerceAtLeast(0)
                val updatedLifetime = if (deltaCredits > 0) lifetime + deltaCredits else lifetime
                tx.update(
                    userRef,
                    mapOf(
                        "creditsBalance" to updatedBalance,
                        "lifetimeCreditsEarned" to updatedLifetime,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedBalance
            }.await()

            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = if (deltaCredits > 0) "ADMIN_GRANT_CREDITS" else "ADMIN_DEDUCT_CREDITS",
                targetId = targetUser.userId,
                details = "Adjusted credits by $deltaCredits (new balance=$newBalance). Reason: ${reason.trim()}"
            )
            val sign = if (deltaCredits > 0) "+$deltaCredits" else "$deltaCredits"
            Result.success("Updated ${targetUser.displayName.ifBlank { targetUser.email }} by $sign credits (Balance: $newBalance).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("adjustUserCreditsAsAdmin", e)
            Result.failure(e)
        }
    }

    /**
     * Real Firestore subscription tier activation / modification / revocation by Admin/Owner.
     */
    suspend fun updateUserSubscriptionAsAdmin(
        targetUser: UserWallet,
        newTier: SubscriptionTier,
        durationDays: Int,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required to manage subscriptions."))
        }
        if (targetUser.isOwner || targetUser.role.equals("owner", ignoreCase = true)) {
            return Result.failure(SecurityException("Owner Master permanent access cannot be modified."))
        }
        if (reason.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Please provide an audit reason for subscription change."))
        }
        val clampedDays = durationDays.coerceIn(0, 3650)
        val expiresAtMs = if (newTier == SubscriptionTier.FREE) {
            0L
        } else {
            val effectiveDays = if (clampedDays > 0) clampedDays else if (newTier == SubscriptionTier.ONE_DAY) 1 else 30
            System.currentTimeMillis() + effectiveDays * 86_400_000L
        }
        return try {
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "planId" to newTier.id,
                    "subscriptionExpiresAtMs" to expiresAtMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "ADMIN_UPDATE_SUBSCRIPTION",
                targetId = targetUser.userId,
                details = "Set plan=${newTier.id} (${newTier.displayName}), durationDays=$clampedDays. Reason: ${reason.trim()}"
            )
            Result.success("Updated ${targetUser.displayName.ifBlank { targetUser.email }} to ${newTier.displayName}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("updateUserSubscriptionAsAdmin", e)
            Result.failure(e)
        }
    }

    /**
     * Real Firestore enable/disable toggle for Core AI Tools, Student Tools, Themes, Icons, or AI Providers.
     */
    suspend fun toggleCatalogDisabledId(
        configField: String,
        itemId: String,
        itemName: String,
        currentlyDisabledIds: List<String>,
        disable: Boolean,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        val requiredOwnerOnly = configField == "disabledProviderIds"
        if (requiredOwnerOnly && !actorRole.canManageRolesAndOwnerSettings()) {
            return Result.failure(SecurityException("Only the verified Owner Master account can manage AI API providers."))
        }
        if (!actorRole.canManageContent()) {
            return Result.failure(SecurityException("Content Manager, Admin, or Owner role required."))
        }
        val allowedFields = setOf(
            "disabledCoreToolIds",
            "disabledStudentToolIds",
            "disabledSecurityToolIds",
            "disabledThemeIds",
            "disabledIconIds",
            "disabledProviderIds"
        )
        if (configField !in allowedFields) {
            return Result.failure(IllegalArgumentException("Unsupported catalog field: $configField"))
        }
        return try {
            val updatedList = currentlyDisabledIds.toMutableSet().apply {
                if (disable) add(itemId) else remove(itemId)
            }.toList()
            db.collection("admin_config").document("platform").set(
                mapOf(
                    configField to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = if (disable) "DISABLE_CATALOG_ITEM" else "ENABLE_CATALOG_ITEM",
                targetId = itemId,
                details = "${if (disable) "Disabled" else "Enabled"} '$itemName' in $configField"
            )
            Result.success("${if (disable) "Disabled" else "Enabled"} $itemName.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("toggleCatalogDisabledId", e)
            Result.failure(e)
        }
    }

    fun observeAdminNotifications(): Flow<List<AdminBroadcastNotification>> =
        db.collection("admin_notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminBroadcastNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun publishAdminNotification(
        title: String,
        body: String,
        audience: String,
        priority: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required to publish notifications."))
        }
        val cleanTitle = title.trim().take(140)
        val cleanBody = body.trim().take(1000)
        if (cleanTitle.length < 2 || cleanBody.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid notification title and message body."))
        }
        val safeAudience = audience.uppercase().takeIf { it in setOf("ALL", "FREE", "PRO", "PENDING") } ?: "ALL"
        val safePriority = priority.uppercase().takeIf { it in setOf("NORMAL", "HIGH", "CRITICAL") } ?: "NORMAL"
        return try {
            val ref = db.collection("admin_notifications").document()
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "audience" to safeAudience,
                    "priority" to safePriority,
                    "active" to true,
                    "createdBy" to actorUid,
                    "createdByRole" to actorRole.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = "PUBLISH_NOTIFICATION",
                targetId = ref.id,
                details = "Published '$cleanTitle' to $safeAudience ($safePriority)"
            )
            Result.success("Broadcast notification published.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AerovantTelemetry.recordApiError("publishAdminNotification", e)
            Result.failure(e)
        }
    }

    suspend fun setAdminNotificationActive(
        notification: AdminBroadcastNotification,
        active: Boolean,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (!actorRole.canApprovePayments()) {
            return Result.failure(SecurityException("Administrator permission required."))
        }
        return try {
            db.collection("admin_notifications").document(notification.id).update(
                mapOf(
                    "title" to notification.title.take(140),
                    "body" to notification.body.take(1000),
                    "audience" to notification.audience,
                    "priority" to notification.priority,
                    "active" to active
                )
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actorRole = actorRole.id,
                action = if (active) "REACTIVATE_NOTIFICATION" else "ARCHIVE_NOTIFICATION",
                targetId = notification.id,
                details = "Set notification '${notification.title}' active=$active"
            )
            Result.success(if (active) "Notification reactivated." else "Notification archived.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
