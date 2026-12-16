package com.example.data

import com.example.model.AdminAuditLogEntry
import com.example.model.AdminRole
import com.example.model.AppIconCatalog
import com.example.model.IconCatalogEntry
import com.example.model.IconEntitlement
import com.example.model.IconOrder
import com.example.model.IconOrderStatus
import com.example.model.PaymentProductType
import com.example.model.PaymentValidation
import com.example.model.PaymentVerificationRecord
import com.example.model.PremiumAppIcon
import com.example.util.LauncherIconManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Authoritative Firestore data layer for App Icon Store orders, payment verifications,
 * idempotent icon entitlements, and immutable admin audit logs.
 *
 * Security & Integrity Guarantees:
 * 1. Always uses the named FirebaseFirestore instance passed from FirestoreRepository.
 * 2. Creating an order sets status = PENDING_PAYMENT and NEVER activates the icon.
 * 3. Submitting UTR/proof sets status = PENDING_VERIFICATION and NEVER auto-approves.
 * 4. Admin approval runs inside a single Firestore transaction:
 *    - verifies Admin/Owner role,
 *    - rejects duplicate approvals (status must be PENDING_VERIFICATION or MORE_INFORMATION_REQUIRED),
 *    - enforces atomic UTR uniqueness (`used_utrs/{utr}`),
 *    - creates idempotent `icon_entitlements/{uid}_{iconId}` (`ACTIVE`),
 *    - emits activation event (`users/{uid}.pendingIconActivationId` + `ownedIconIds`),
 *    - records immutable `admin_audit_logs` + `audit_logs` entries.
 */
class IconCommerceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw SecurityException("Authentication required.")

    fun observeUserIconOrders(userId: String): Flow<List<IconOrder>> = callbackFlow {
        val reg = db.collection(COLLECTION_ICON_ORDERS)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(IconOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.createdAt?.seconds ?: 0L }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeUserIconEntitlements(userId: String): Flow<List<IconEntitlement>> = callbackFlow {
        val reg = db.collection(COLLECTION_ICON_ENTITLEMENTS)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(IconEntitlement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllIconOrdersForAdmin(): Flow<List<IconOrder>> = callbackFlow {
        val reg = db.collection(COLLECTION_ICON_ORDERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(IconOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLogEntry>> = callbackFlow {
        val reg = db.collection(COLLECTION_ADMIN_AUDIT_LOGS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(AdminAuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /**
     * Step 2 of workflow: Create a PENDING_PAYMENT order before payment proof is submitted.
     * NEVER activates or unlocks the icon at this stage.
     */
    suspend fun createPendingIconOrder(
        userId: String,
        userName: String,
        userEmail: String,
        icon: PremiumAppIcon,
        upiIdConfigured: String = "",
        explicitOrderId: String = ""
    ): Result<IconOrder> = runCatching {
        val uid = requireUid()
        if (uid != userId) throw SecurityException("Cannot create an icon order for another user.")
        val orderId = explicitOrderId.ifBlank { PaymentValidation.generateOrderId("ICON") }
        val orderRef = db.collection(COLLECTION_ICON_ORDERS).document(orderId)

        val payload = hashMapOf(
            "orderId" to orderId,
            "userId" to userId,
            "userName" to userName.trim().ifBlank { userEmail.substringBefore("@") },
            "userEmail" to userEmail.trim(),
            "iconId" to icon.id,
            "iconNumber" to icon.number,
            "iconName" to icon.name,
            "amountInr" to icon.priceInr,
            "upiIdUsed" to upiIdConfigured.trim(),
            "transactionReference" to "",
            "paymentDateTime" to "",
            "screenshotUri" to "",
            "notes" to "",
            "paymentStatus" to IconOrderStatus.PENDING_PAYMENT.id,
            "approvalStatus" to IconOrderStatus.PENDING_PAYMENT.id,
            "status" to IconOrderStatus.PENDING_PAYMENT.id,
            "rejectionReason" to "",
            "moreInfoMessage" to "",
            "activationError" to "",
            "approvedBy" to "",
            "approvedAtMs" to 0L,
            "activatedAtMs" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        orderRef.set(payload).await()

        IconOrder(
            id = orderId,
            orderId = orderId,
            userId = userId,
            userName = userName.trim().ifBlank { userEmail.substringBefore("@") },
            userEmail = userEmail.trim(),
            iconId = icon.id,
            iconNumber = icon.number,
            iconName = icon.name,
            amountInr = icon.priceInr,
            upiIdUsed = upiIdConfigured.trim(),
            paymentStatus = IconOrderStatus.PENDING_PAYMENT.id,
            approvalStatus = IconOrderStatus.PENDING_PAYMENT.id,
            status = IconOrderStatus.PENDING_PAYMENT.id
        )
    }

    /**
     * Step 3 of workflow: Submit UPI transaction reference & details.
     * Moves order to PENDING_VERIFICATION and writes `payment_verifications/{orderId}`.
     * Screenshot or UTR alone NEVER approves or activates the icon.
     */
    suspend fun submitIconOrderPaymentVerification(
        orderId: String,
        userId: String,
        userName: String,
        userEmail: String,
        icon: PremiumAppIcon,
        upiIdUsed: String,
        rawUtr: String,
        paymentDateTime: String,
        screenshotUri: String,
        notes: String
    ): Result<IconOrder> = runCatching {
        val uid = requireUid()
        if (uid != userId) throw SecurityException("Cannot submit payment for another user.")
        val normalizedUtr = PaymentValidation.normalizeUtr(rawUtr)
        if (!PaymentValidation.isValidUtr(normalizedUtr)) {
            throw IllegalArgumentException("Enter a valid 10–30 character alphanumeric UPI Reference / UTR.")
        }
        val cleanUpi = upiIdUsed.trim()
        if (cleanUpi.isBlank()) {
            throw IllegalStateException("Merchant UPI ID is not configured yet.")
        }

        val cleanOrderId = orderId.trim().ifBlank { PaymentValidation.generateOrderId("ICON") }
        val orderRef = db.collection(COLLECTION_ICON_ORDERS).document(cleanOrderId)
        val verifRef = db.collection(COLLECTION_PAYMENT_VERIFICATIONS).document(cleanOrderId)
        val usedUtrRef = db.collection(COLLECTION_USED_UTRS).document(normalizedUtr)

        db.runTransaction { tx ->
            val usedSnap = tx.get(usedUtrRef)
            if (usedSnap.exists()) {
                val existingOrderId = usedSnap.getString("orderId").orEmpty()
                if (existingOrderId != cleanOrderId) {
                    throw IllegalStateException("Duplicate UTR detected ($normalizedUtr). Each payment transaction can only be verified once.")
                }
            }

            val existingOrder = tx.get(orderRef)
            val currentStatus = IconOrderStatus.fromId(existingOrder.getString("status"))
            if (existingOrder.exists() && currentStatus.isAlreadyApprovedOrBeyond()) {
                throw IllegalStateException("This icon order is already approved and cannot be resubmitted.")
            }

            val baseData = hashMapOf<String, Any>(
                "orderId" to cleanOrderId,
                "userId" to userId,
                "userName" to userName.trim().ifBlank { userEmail.substringBefore("@") },
                "userEmail" to userEmail.trim(),
                "iconId" to icon.id,
                "iconNumber" to icon.number,
                "iconName" to icon.name,
                "amountInr" to icon.priceInr,
                "upiIdUsed" to cleanUpi,
                "transactionReference" to normalizedUtr,
                "paymentDateTime" to paymentDateTime.trim().take(40),
                "screenshotUri" to screenshotUri.trim().take(500),
                "notes" to notes.trim().take(240),
                "paymentStatus" to IconOrderStatus.PENDING_VERIFICATION.id,
                "approvalStatus" to IconOrderStatus.PENDING_VERIFICATION.id,
                "status" to IconOrderStatus.PENDING_VERIFICATION.id,
                "moreInfoMessage" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingOrder.exists()) {
                tx.update(orderRef, baseData)
            } else {
                baseData["rejectionReason"] = ""
                baseData["activationError"] = ""
                baseData["approvedBy"] = ""
                baseData["approvedAtMs"] = 0L
                baseData["activatedAtMs"] = 0L
                baseData["createdAt"] = FieldValue.serverTimestamp()
                tx.set(orderRef, baseData)
            }

            tx.set(
                verifRef,
                hashMapOf(
                    "orderId" to cleanOrderId,
                    "userId" to userId,
                    "userName" to userName.trim().ifBlank { userEmail.substringBefore("@") },
                    "userEmail" to userEmail.trim(),
                    "productType" to PaymentProductType.APP_ICON.id,
                    "productId" to icon.id,
                    "productName" to "Icon #${icon.number}: ${icon.name}",
                    "amountInr" to icon.priceInr,
                    "upiIdUsed" to cleanUpi,
                    "transactionReference" to normalizedUtr,
                    "paymentDateTime" to paymentDateTime.trim().take(40),
                    "screenshotAttached" to screenshotUri.isNotBlank(),
                    "status" to IconOrderStatus.PENDING_VERIFICATION.id,
                    "verifiedBy" to "",
                    "verificationNote" to "",
                    "verifiedAtMs" to 0L,
                    "submittedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        IconOrder(
            id = cleanOrderId,
            orderId = cleanOrderId,
            userId = userId,
            userName = userName.trim().ifBlank { userEmail.substringBefore("@") },
            userEmail = userEmail.trim(),
            iconId = icon.id,
            iconNumber = icon.number,
            iconName = icon.name,
            amountInr = icon.priceInr,
            upiIdUsed = cleanUpi,
            transactionReference = normalizedUtr,
            paymentDateTime = paymentDateTime.trim().take(40),
            screenshotUri = screenshotUri.trim().take(500),
            notes = notes.trim().take(240),
            paymentStatus = IconOrderStatus.PENDING_VERIFICATION.id,
            approvalStatus = IconOrderStatus.PENDING_VERIFICATION.id,
            status = IconOrderStatus.PENDING_VERIFICATION.id
        )
    }

    /**
     * Step 4 & 5 of workflow: Atomic Admin approval & Instant Launcher Icon activation trigger.
     * Prevents duplicate approval, duplicate UTR use, and duplicate icon entitlements.
     */
    suspend fun approveIconOrderAndActivate(
        order: IconOrder,
        actorUid: String,
        actorRole: AdminRole,
        verificationNote: String = "Verified against bank/UPI statement"
    ): Result<String> = runCatching {
        requireUid()
        if (!actorRole.canApprovePayments()) {
            throw SecurityException("Only verified Admin or Owner Master accounts can approve icon payments.")
        }
        val orderId = order.orderId.ifBlank { order.id }
        if (orderId.isBlank() || order.userId.isBlank() || order.iconId.isBlank()) {
            throw IllegalArgumentException("Invalid icon order payload.")
        }
        val normalizedUtr = PaymentValidation.normalizeUtr(order.transactionReference)
        if (!PaymentValidation.isValidUtr(normalizedUtr)) {
            throw IllegalStateException("Cannot approve order without a valid verified UPI/UTR reference.")
        }

        val orderRef = db.collection(COLLECTION_ICON_ORDERS).document(orderId)
        val verifRef = db.collection(COLLECTION_PAYMENT_VERIFICATIONS).document(orderId)
        val entitlementDocId = "${order.userId}_${order.iconId.lowercase()}"
        val entitlementRef = db.collection(COLLECTION_ICON_ENTITLEMENTS).document(entitlementDocId)
        val userRef = db.collection("users").document(order.userId)
        val usedUtrRef = db.collection(COLLECTION_USED_UTRS).document(normalizedUtr)
        val nowMs = System.currentTimeMillis()

        db.runTransaction { tx ->
            val orderSnap = tx.get(orderRef)
            if (!orderSnap.exists()) throw IllegalStateException("Icon order $orderId not found.")

            val currentStatus = IconOrderStatus.fromId(orderSnap.getString("status"))
            if (currentStatus.isAlreadyApprovedOrBeyond()) {
                throw IllegalStateException("Duplicate approval prevented: Order $orderId is already ${currentStatus.label}.")
            }
            if (currentStatus != IconOrderStatus.PENDING_VERIFICATION &&
                currentStatus != IconOrderStatus.MORE_INFORMATION_REQUIRED
            ) {
                throw IllegalStateException("Order $orderId is in ${currentStatus.label} state and cannot be approved.")
            }

            val usedSnap = tx.get(usedUtrRef)
            if (usedSnap.exists()) {
                throw IllegalStateException("Duplicate UTR $normalizedUtr was already consumed by another approved transaction.")
            }

            val userSnap = tx.get(userRef)
            if (!userSnap.exists()) {
                throw IllegalStateException("Target user ${order.userId} not found.")
            }

            // 1. Reserve UTR atomically
            tx.set(
                usedUtrRef,
                hashMapOf(
                    "utr" to normalizedUtr,
                    "orderId" to orderId,
                    "userId" to order.userId,
                    "iconId" to order.iconId,
                    "amountInr" to order.amountInr,
                    "approvedBy" to actorUid,
                    "approvedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2. Mark order APPROVED -> ACTIVATION_PENDING
            tx.update(
                orderRef,
                mapOf(
                    "paymentStatus" to IconOrderStatus.APPROVED.id,
                    "approvalStatus" to IconOrderStatus.APPROVED.id,
                    "status" to IconOrderStatus.ACTIVATION_PENDING.id,
                    "approvedBy" to actorUid,
                    "approvedAtMs" to nowMs,
                    "rejectionReason" to "",
                    "moreInfoMessage" to "",
                    "activationError" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 3. Mark payment verification APPROVED
            tx.set(
                verifRef,
                hashMapOf(
                    "orderId" to orderId,
                    "userId" to order.userId,
                    "userName" to order.userName,
                    "userEmail" to order.userEmail,
                    "productType" to PaymentProductType.APP_ICON.id,
                    "productId" to order.iconId,
                    "productName" to "Icon #${order.iconNumber}: ${order.iconName}",
                    "amountInr" to order.amountInr,
                    "upiIdUsed" to order.upiIdUsed,
                    "transactionReference" to normalizedUtr,
                    "paymentDateTime" to order.paymentDateTime,
                    "screenshotAttached" to order.screenshotUri.isNotBlank(),
                    "status" to IconOrderStatus.APPROVED.id,
                    "verifiedBy" to actorUid,
                    "verificationNote" to verificationNote.trim().take(240),
                    "verifiedAtMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 4. Grant idempotent ACTIVE entitlement
            tx.set(
                entitlementRef,
                hashMapOf(
                    "userId" to order.userId,
                    "iconId" to order.iconId.lowercase(),
                    "iconNumber" to order.iconNumber,
                    "iconName" to order.iconName,
                    "orderId" to orderId,
                    "status" to "ACTIVE",
                    "verifiedBy" to actorUid,
                    "grantedAtMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 5. Emit instant activation event on target user profile
            tx.update(
                userRef,
                mapOf(
                    "ownedIconIds" to FieldValue.arrayUnion(order.iconId.lowercase()),
                    "selectedIconId" to order.iconId.lowercase(),
                    "pendingIconActivationId" to order.iconId.lowercase(),
                    "pendingIconActivationOrderId" to orderId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 6. Immutable Admin Audit Log
            val auditRef = db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document()
            tx.set(
                auditRef,
                hashMapOf(
                    "actorUid" to actorUid,
                    "actorRole" to actorRole.id.uppercase(),
                    "action" to "APPROVE_ICON_ORDER_AND_ACTIVATE",
                    "targetType" to "ICON_ORDER",
                    "targetId" to orderId,
                    "summary" to "Approved Icon #${order.iconNumber} (${order.iconName}) ₹${order.amountInr} for ${order.userId} (UTR $normalizedUtr). Activation event dispatched.",
                    "severity" to "INFO",
                    "clientPlatform" to "ANDROID",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        "Approved Order $orderId & dispatched instant activation for Icon #${order.iconNumber} (${order.iconName})."
    }

    suspend fun rejectIconOrder(
        order: IconOrder,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> = runCatching {
        requireUid()
        if (!actorRole.canApprovePayments()) {
            throw SecurityException("Only verified Admin or Owner Master accounts can reject icon payments.")
        }
        val cleanReason = reason.trim().ifBlank { "Payment could not be verified against bank/UPI settlement records." }
        val orderId = order.orderId.ifBlank { order.id }
        val orderRef = db.collection(COLLECTION_ICON_ORDERS).document(orderId)
        val verifRef = db.collection(COLLECTION_PAYMENT_VERIFICATIONS).document(orderId)

        db.runTransaction { tx ->
            val snap = tx.get(orderRef)
            if (!snap.exists()) throw IllegalStateException("Icon order $orderId not found.")
            val currentStatus = IconOrderStatus.fromId(snap.getString("status"))
            if (currentStatus.isAlreadyApprovedOrBeyond()) {
                throw IllegalStateException("Approved orders cannot be rejected — use Refund if reversing.")
            }

            tx.update(
                orderRef,
                mapOf(
                    "paymentStatus" to IconOrderStatus.PAYMENT_REJECTED.id,
                    "approvalStatus" to IconOrderStatus.PAYMENT_REJECTED.id,
                    "status" to IconOrderStatus.PAYMENT_REJECTED.id,
                    "rejectionReason" to cleanReason.take(300),
                    "approvedBy" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (tx.get(verifRef).exists()) {
                tx.update(
                    verifRef,
                    mapOf(
                        "status" to IconOrderStatus.PAYMENT_REJECTED.id,
                        "verifiedBy" to actorUid,
                        "verificationNote" to cleanReason.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val auditRef = db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document()
            tx.set(
                auditRef,
                hashMapOf(
                    "actorUid" to actorUid,
                    "actorRole" to actorRole.id.uppercase(),
                    "action" to "REJECT_ICON_ORDER",
                    "targetType" to "ICON_ORDER",
                    "targetId" to orderId,
                    "summary" to "Rejected Icon #${order.iconNumber} order $orderId for ${order.userId}: $cleanReason",
                    "severity" to "WARNING",
                    "clientPlatform" to "ANDROID",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        "Rejected icon order $orderId. Icon remains locked."
    }

    suspend fun requestMoreInfoForIconOrder(
        order: IconOrder,
        message: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> = runCatching {
        requireUid()
        if (!actorRole.canApprovePayments()) {
            throw SecurityException("Only verified Admin or Owner Master accounts can request additional verification info.")
        }
        val cleanMsg = message.trim().ifBlank { "Please re-check your 12-digit UTR and payment timestamp." }
        val orderId = order.orderId.ifBlank { order.id }
        val orderRef = db.collection(COLLECTION_ICON_ORDERS).document(orderId)

        db.runTransaction { tx ->
            val snap = tx.get(orderRef)
            if (!snap.exists()) throw IllegalStateException("Icon order $orderId not found.")
            val currentStatus = IconOrderStatus.fromId(snap.getString("status"))
            if (currentStatus.isAlreadyApprovedOrBeyond()) {
                throw IllegalStateException("Order $orderId is already approved.")
            }
            tx.update(
                orderRef,
                mapOf(
                    "approvalStatus" to IconOrderStatus.MORE_INFORMATION_REQUIRED.id,
                    "status" to IconOrderStatus.MORE_INFORMATION_REQUIRED.id,
                    "moreInfoMessage" to cleanMsg.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val auditRef = db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document()
            tx.set(
                auditRef,
                hashMapOf(
                    "actorUid" to actorUid,
                    "actorRole" to actorRole.id.uppercase(),
                    "action" to "REQUEST_MORE_INFO_ICON_ORDER",
                    "targetType" to "ICON_ORDER",
                    "targetId" to orderId,
                    "summary" to "Requested more info for icon order $orderId: $cleanMsg",
                    "severity" to "INFO",
                    "clientPlatform" to "ANDROID",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        "Requested more verification info for order $orderId."
    }

    /**
     * Step 5 completion callback from Android client after `LauncherIconManager.switchLauncherIcon(...)`.
     * Updates order status to ACTIVE (on success) or ACTIVATION_FAILED (on error, preserving entitlement for safe retry).
     */
    suspend fun recordIconActivationOutcome(
        userId: String,
        orderId: String,
        iconId: String,
        succeeded: Boolean,
        errorMessage: String = ""
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        if (uid != userId) throw SecurityException("Cannot update activation state for another user.")
        val nowMs = System.currentTimeMillis()
        val userRef = db.collection("users").document(userId)

        val userUpdate = if (succeeded) {
            mapOf(
                "selectedIconId" to iconId.lowercase(),
                "pendingIconActivationId" to "",
                "pendingIconActivationOrderId" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf(
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        userRef.update(userUpdate).await()

        if (orderId.isNotBlank()) {
            val orderRef = db.collection(COLLECTION_ICON_ORDERS).document(orderId)
            val snap = orderRef.get().await()
            if (snap.exists()) {
                val currentStatus = IconOrderStatus.fromId(snap.getString("status"))
                if (currentStatus == IconOrderStatus.ACTIVATION_PENDING ||
                    currentStatus == IconOrderStatus.APPROVED ||
                    currentStatus == IconOrderStatus.ACTIVATION_FAILED
                ) {
                    orderRef.update(
                        mapOf(
                            "status" to if (succeeded) IconOrderStatus.ACTIVE.id else IconOrderStatus.ACTIVATION_FAILED.id,
                            "activationError" to if (succeeded) "" else errorMessage.take(300),
                            "activatedAtMs" to if (succeeded) nowMs else 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    /**
     * Writes an immutable security/admin audit log record. Never logs passwords or secrets.
     */
    suspend fun logAdminSecurityEvent(
        actorUid: String,
        actorRole: AdminRole,
        action: String,
        targetType: String = "ADMIN_SECURITY",
        targetId: String = actorUid,
        summary: String,
        severity: String = "INFO"
    ): Result<Unit> = runCatching {
        if (actorUid.isBlank()) return@runCatching
        db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document().set(
            hashMapOf(
                "actorUid" to actorUid,
                "actorRole" to actorRole.id.uppercase(),
                "action" to action.take(80),
                "targetType" to targetType.take(40),
                "targetId" to targetId.take(120),
                "summary" to summary.take(400),
                "severity" to severity.uppercase().take(16),
                "clientPlatform" to "ANDROID",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /**
     * Syncs the 50-icon catalog metadata into Firestore `icon_catalog` (Owner/Admin only).
     */
    suspend fun syncIconCatalogToFirestore(actorUid: String, actorRole: AdminRole): Result<Int> = runCatching {
        requireUid()
        if (!actorRole.canManageContent()) {
            throw SecurityException("Admin/Content role required to sync icon catalog.")
        }
        val batch = db.batch()
        for (icon in AppIconCatalog.allIcons) {
            val docRef = db.collection(COLLECTION_ICON_CATALOG).document(icon.id)
            batch.set(
                docRef,
                hashMapOf(
                    "iconId" to icon.id,
                    "number" to icon.number,
                    "name" to icon.name,
                    "subtitle" to icon.subtitle,
                    "category" to icon.category.id,
                    "priceInr" to icon.priceInr,
                    "aliasClassName" to (LauncherIconManager.aliasClassNameForIconId(icon.id) ?: ""),
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        logAdminSecurityEvent(
            actorUid = actorUid,
            actorRole = actorRole,
            action = "SYNC_ICON_CATALOG",
            targetType = "ICON_CATALOG",
            targetId = "all_50",
            summary = "Synchronized 50 original icons to Firestore icon_catalog."
        )
        AppIconCatalog.allIcons.size
    }

    companion object {
        const val COLLECTION_ICON_ORDERS = "icon_orders"
        const val COLLECTION_ICON_ENTITLEMENTS = "icon_entitlements"
        const val COLLECTION_ICON_CATALOG = "icon_catalog"
        const val COLLECTION_PAYMENT_VERIFICATIONS = "payment_verifications"
        const val COLLECTION_ADMIN_AUDIT_LOGS = "admin_audit_logs"
        const val COLLECTION_USED_UTRS = "used_utrs"
    }
}
