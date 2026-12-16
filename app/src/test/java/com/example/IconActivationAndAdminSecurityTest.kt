package com.example

import android.content.pm.PackageManager
import com.example.model.AdminRole
import com.example.model.AdminSecurityGateState
import com.example.model.AppIconCatalog
import com.example.model.IconEntitlement
import com.example.model.IconOrder
import com.example.model.IconOrderStatus
import com.example.model.OwnerEntitlementPolicy
import com.example.model.UserWallet
import com.example.util.LauncherAliasStateController
import com.example.util.LauncherIconManager
import com.example.util.LauncherIconPrefsStore
import com.example.util.LauncherIconSwitchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM unit tests verifying Admin Security Gate (rate-limiting, lockout, session expiry,
 * MFA awareness) and real 50-icon Android launcher alias switching across all 13 requested cases.
 */
class IconActivationAndAdminSecurityTest {

    private class FakeAliasController(
        var throwOnSwitch: Throwable? = null
    ) : LauncherAliasStateController {
        val states = mutableMapOf<String, Int>()
        val operations = mutableListOf<String>()

        override fun getComponentEnabledSetting(packageName: String, className: String): Int {
            return states["$packageName/$className"] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }

        override fun setComponentEnabledSetting(
            packageName: String,
            className: String,
            newState: Int,
            flags: Int
        ) {
            throwOnSwitch?.let { throw it }
            require(flags == PackageManager.DONT_KILL_APP) {
                "Launcher alias switch must use PackageManager.DONT_KILL_APP"
            }
            states["$packageName/$className"] = newState
            operations.add("$className=$newState")
        }
    }

    private class InMemoryIconPrefsStore : LauncherIconPrefsStore {
        private val map = mutableMapOf<String, String>()
        var lastSwitchMs: Long = 0L

        override fun getString(key: String, defaultValue: String): String =
            map[key]?.ifBlank { defaultValue } ?: defaultValue

        override fun putState(activeIconId: String, lastAppliedOrderId: String, switchedAtMs: Long) {
            map[LauncherIconManager.KEY_ACTIVE_ICON_ID] = activeIconId
            if (lastAppliedOrderId.isNotBlank()) {
                map[LauncherIconManager.KEY_LAST_APPLIED_ORDER_ID] = lastAppliedOrderId
            }
            lastSwitchMs = switchedAtMs
        }
    }

    @Test
    fun testCases1And2_AdminSecurityGateRateLimitingLockoutSessionExpiryAndMfa() {
        val baseNow = 1_800_000_000_000L
        var gate = AdminSecurityGateState(sessionTimeoutMinutes = 15, mfaEnrolledCount = 1)
        assertTrue(gate.hasMfaEnrolled())
        assertFalse(gate.isSessionActive(baseNow))
        assertFalse(gate.isLockedOut(baseNow))

        // 4 failed attempts flag suspicious activity at #3, not locked yet
        repeat(4) { i ->
            gate = gate.recordFailedAttempt(baseNow + i * 1_000L)
        }
        assertEquals(4, gate.failedAttempts)
        assertTrue(gate.suspiciousActivityFlagged)
        assertFalse(gate.isLockedOut(baseNow + 5_000L))

        // 5th failed attempt triggers 5-minute lockout
        gate = gate.recordFailedAttempt(baseNow + 10_000L)
        assertEquals(5, gate.failedAttempts)
        assertTrue(gate.isLockedOut(baseNow + 11_000L))
        assertTrue(gate.lockoutRemainingSeconds(baseNow + 11_000L) in 290L..300L)

        // Lockout expires after 5 minutes, verified unlock resets counters & starts 15m session
        val afterCooldown = baseNow + 10_000L + AdminSecurityGateState.LOCKOUT_DURATION_MS + 1_000L
        assertFalse(gate.isLockedOut(afterCooldown))
        gate = gate.recordVerifiedUnlock(afterCooldown)
        assertEquals(0, gate.failedAttempts)
        assertFalse(gate.suspiciousActivityFlagged)
        assertTrue(gate.isSessionActive(afterCooldown + 60_000L))
        assertEquals(14, gate.remainingSessionMinutes(afterCooldown + 60_000L))

        // Session expires after 15 minutes
        assertFalse(gate.isSessionActive(afterCooldown + 16 * 60_000L))

        // Manual lock immediately invalidates session
        gate = gate.recordVerifiedUnlock(afterCooldown + 20 * 60_000L)
        assertTrue(gate.isSessionActive(afterCooldown + 21 * 60_000L))
        gate = gate.lockSession()
        assertFalse(gate.isSessionActive(afterCooldown + 21 * 60_000L))
    }

    @Test
    fun testCases3To5_UnapprovedPendingOrRejectedOrderCannotActivateLauncherIcon() {
        val controller = FakeAliasController()
        val prefs = InMemoryIconPrefsStore()
        val manager = LauncherIconManager("com.aistudio.aerovant.k7m2xp", controller, prefs)

        val buyerWallet = UserWallet(
            userId = "buyer_uid_1",
            role = AdminRole.USER.id,
            accountStatus = "APPROVED",
            ownedIconIds = emptyList()
        )

        // Step 2: PENDING_PAYMENT order does NOT grant entitlement
        val pendingOrder = IconOrder(
            orderId = "ICON-2027-0001",
            userId = "buyer_uid_1",
            iconId = "icon_06",
            iconNumber = 6,
            iconName = "Bharat Valor Striker",
            amountInr = 50,
            status = IconOrderStatus.PENDING_PAYMENT.id
        )
        assertFalse(IconOrderStatus.fromId(pendingOrder.status).isAlreadyApprovedOrBeyond())

        // Attempting to switch before admin approval MUST be Denied
        val deniedPending = manager.switchLauncherIcon(
            targetIconId = "icon_06",
            wallet = buyerWallet,
            entitlements = emptyList(),
            orderId = pendingOrder.orderId
        )
        assertTrue(deniedPending is LauncherIconSwitchResult.Denied)
        assertEquals(0, controller.operations.size)
        assertEquals("icon_01", manager.getPersistedActiveIconId())

        // Step 3: PENDING_VERIFICATION (UTR submitted) still MUST NOT activate
        val verifyingOrder = pendingOrder.copy(
            transactionReference = "412345678901",
            status = IconOrderStatus.PENDING_VERIFICATION.id
        )
        assertFalse(IconOrderStatus.fromId(verifyingOrder.status).isAlreadyApprovedOrBeyond())
        val deniedVerifying = manager.switchLauncherIcon(
            targetIconId = "icon_06",
            wallet = buyerWallet,
            entitlements = emptyList(),
            orderId = verifyingOrder.orderId
        )
        assertTrue(deniedVerifying is LauncherIconSwitchResult.Denied)

        // Case 5: PAYMENT_REJECTED stays terminal blocked and keeps icon locked
        assertTrue(IconOrderStatus.PAYMENT_REJECTED.isTerminalBlocked())
        val revokedEntitlement = IconEntitlement(
            id = "buyer_uid_1_icon_06",
            userId = "buyer_uid_1",
            iconId = "icon_06",
            status = "REVOKED"
        )
        assertFalse(manager.isIconEntitled("icon_06", buyerWallet, listOf(revokedEntitlement)))
    }

    @Test
    fun testCases6To9_AdminApprovalActivatesRealAliasZeroDuplicatesAndPersistsAcrossRestart() {
        val controller = FakeAliasController()
        val prefs = InMemoryIconPrefsStore()
        val manager = LauncherIconManager("com.aistudio.aerovant.k7m2xp", controller, prefs)

        // Backend approved order -> active entitlement + ownedIconIds + pendingIconActivationId
        val approvedWallet = UserWallet(
            userId = "buyer_uid_1",
            accountStatus = "APPROVED",
            ownedIconIds = listOf("icon_06"),
            pendingIconActivationId = "icon_06",
            pendingIconActivationOrderId = "ICON-2027-0001"
        )
        val activeEntitlement = IconEntitlement(
            id = "buyer_uid_1_icon_06",
            userId = "buyer_uid_1",
            iconId = "icon_06",
            iconNumber = 6,
            iconName = "Bharat Valor Striker",
            orderId = "ICON-2027-0001",
            status = "ACTIVE"
        )

        val result = manager.switchLauncherIcon(
            targetIconId = "icon_06",
            wallet = approvedWallet,
            entitlements = listOf(activeEntitlement),
            orderId = "ICON-2027-0001"
        )
        assertTrue(result is LauncherIconSwitchResult.Activated)
        val activated = result as LauncherIconSwitchResult.Activated
        assertEquals("icon_06", activated.iconId)
        assertEquals("com.example.LauncherIcon06", activated.aliasClassName)

        // Target alias enabled FIRST, then all other 49 disabled -> strictly 1 enabled alias (ZERO duplicates!)
        assertEquals("com.example.LauncherIcon06=${PackageManager.COMPONENT_ENABLED_STATE_ENABLED}", controller.operations.first())
        assertEquals(1, manager.countEnabledAliases())
        assertEquals("icon_06", manager.resolveCurrentlyEnabledIconId())
        assertEquals("icon_06", manager.getPersistedActiveIconId())
        assertEquals("ICON-2027-0001", manager.getLastAppliedOrderId())

        // Case 8: Simulated app restart -> new LauncherIconManager reads same PackageManager + Prefs state
        val restartedManager = LauncherIconManager("com.aistudio.aerovant.k7m2xp", controller, prefs)
        assertEquals("icon_06", restartedManager.resolveCurrentlyEnabledIconId())
        assertEquals("icon_06", restartedManager.getPersistedActiveIconId())
        assertEquals(1, restartedManager.countEnabledAliases())

        // Re-switching to already active icon returns AlreadyActive without churning aliases
        val idempotent = restartedManager.switchLauncherIcon(
            targetIconId = "icon_06",
            wallet = approvedWallet,
            entitlements = listOf(activeEntitlement),
            orderId = "ICON-2027-0001"
        )
        assertTrue(idempotent is LauncherIconSwitchResult.AlreadyActive)
    }

    @Test
    fun testCases10And11_DuplicateApprovalGuardAndActivationFailureRetryWithoutRecharging() {
        // Case 10: Already approved/active statuses block duplicate approval
        assertTrue(IconOrderStatus.APPROVED.isAlreadyApprovedOrBeyond())
        assertTrue(IconOrderStatus.ACTIVATION_PENDING.isAlreadyApprovedOrBeyond())
        assertTrue(IconOrderStatus.ACTIVE.isAlreadyApprovedOrBeyond())
        assertTrue(IconOrderStatus.ACTIVATION_FAILED.isAlreadyApprovedOrBeyond())

        // Case 11: Launcher failure returns Failed while preserving entitlement so Retry succeeds free
        val controller = FakeAliasController(
            throwOnSwitch = SecurityException("Launcher busy during alias swap")
        )
        val prefs = InMemoryIconPrefsStore()
        val manager = LauncherIconManager("com.aistudio.aerovant.k7m2xp", controller, prefs)

        val approvedWallet = UserWallet(
            userId = "buyer_uid_2",
            accountStatus = "APPROVED",
            ownedIconIds = listOf("icon_12")
        )
        val entitlement = IconEntitlement(
            id = "buyer_uid_2_icon_12",
            userId = "buyer_uid_2",
            iconId = "icon_12",
            status = "ACTIVE"
        )

        val failed = manager.switchLauncherIcon(
            targetIconId = "icon_12",
            wallet = approvedWallet,
            entitlements = listOf(entitlement),
            orderId = "ICON-RETRY-1"
        )
        assertTrue(failed is LauncherIconSwitchResult.Failed)
        // Entitlement is STILL valid — user is NEVER charged again
        assertTrue(manager.isIconEntitled("icon_12", approvedWallet, listOf(entitlement)))

        // Retry after transient failure resolves -> activates cleanly with zero duplicates
        controller.throwOnSwitch = null
        val retried = manager.switchLauncherIcon(
            targetIconId = "icon_12",
            wallet = approvedWallet,
            entitlements = listOf(entitlement),
            orderId = "ICON-RETRY-1",
            forceReapply = true
        )
        assertTrue(retried is LauncherIconSwitchResult.Activated)
        assertEquals(1, manager.countEnabledAliases())
        assertEquals("icon_12", manager.resolveCurrentlyEnabledIconId())
    }

    @Test
    fun testCases12And13_OwnerPermanent50IconUnlockAndCompleteAliasMapping() {
        val controller = FakeAliasController()
        val prefs = InMemoryIconPrefsStore()
        val manager = LauncherIconManager("com.aistudio.aerovant.k7m2xp", controller, prefs)

        val ownerWallet = UserWallet(
            userId = "verified_owner_uid",
            isOwner = true,
            role = AdminRole.OWNER.id,
            accountStatus = "APPROVED",
            ownedIconIds = emptyList() // Even with empty ownedIconIds, verified Owner unlocks all 50!
        )

        // All 50 icons map 1:1 to com.example.LauncherIcon01..50 and are permanently unlocked for Owner
        assertEquals(50, AppIconCatalog.allIcons.size)
        assertEquals(50, LauncherIconManager.allAliasClassNames.size)

        AppIconCatalog.allIcons.forEach { icon ->
            val expectedAlias = "com.example.LauncherIcon${icon.number.toString().padStart(2, '0')}"
            assertEquals(expectedAlias, LauncherIconManager.aliasClassNameForIconId(icon.id))
            assertTrue(
                "Verified Owner must permanently unlock ${icon.id} without payment",
                OwnerEntitlementPolicy.isIconUnlocked(icon.id, ownerWallet, hasOwnerClaim = true)
            )
            assertTrue(manager.isIconEntitled(icon.id, ownerWallet, emptyList(), hasOwnerClaim = true))
        }

        // Owner can immediately switch to icon_50 with zero payment/approval
        val ownerSwitch = manager.switchLauncherIcon(
            targetIconId = "icon_50",
            wallet = ownerWallet,
            entitlements = emptyList(),
            hasOwnerClaim = true
        )
        assertTrue(ownerSwitch is LauncherIconSwitchResult.Activated)
        assertEquals(1, manager.countEnabledAliases())
        assertEquals("icon_50", manager.resolveCurrentlyEnabledIconId())
    }
}
