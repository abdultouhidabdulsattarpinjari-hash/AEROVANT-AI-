package com.example

import com.example.model.CustomImportEntitlement
import com.example.model.CustomImportedEmblem
import com.example.model.OwnerEntitlementPolicy
import com.example.model.PaymentProductType
import com.example.model.PaymentRequest
import com.example.model.PaymentRequestStatus
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Acceptance & Verification Tests for AEROVANT Custom Import System:
 * - Fix Custom Import Unlock Bug (wallet flag + entitlement document)
 * - Admin Approval = Instant Unlock
 * - Owner Free Access (zero payment requirement for custom import & all premium features)
 * - Permanent Purchase Restoration & Reconciliation
 * - Asset model integrity for 512x512 adaptive launcher pipeline
 */
class CustomImportAndEntitlementTest {

    @Test
    fun test01_ownerReceivesCustomImportFreeWithoutPayment() {
        val ownerWallet = UserWallet(
            userId = "aerovant_owner_uid",
            email = "aerovant.official@gmail.com",
            displayName = "Aerovant Owner Master",
            hasCustomImportAccess = false // Even if wallet flag is default false, Owner claim overrides
        )

        // 1. Owner Entitlement Policy test
        val isUnlocked = OwnerEntitlementPolicy.isCustomImportUnlocked(
            wallet = ownerWallet,
            hasCustomImportEntitlement = false,
            hasOwnerClaim = true
        )
        assertTrue("Owner must receive Custom Import FREE forever via master claim", isUnlocked)

        // 2. User Entitlement Service resolution
        val snapshot = UserEntitlementService.resolve(
            wallet = ownerWallet,
            hasOwnerClaim = true
        )
        assertTrue("Owner snapshot must have hasCustomImportAccess = true", snapshot.hasCustomImportAccess)
    }

    @Test
    fun test02_normalUserDefaultsToLockedCustomImport() {
        val customerWallet = UserWallet(
            userId = "customer_uid_100",
            email = "customer@example.com",
            displayName = "Customer User",
            hasCustomImportAccess = false
        )

        val isUnlocked = OwnerEntitlementPolicy.isCustomImportUnlocked(
            wallet = customerWallet,
            hasCustomImportEntitlement = false,
            hasOwnerClaim = false
        )
        assertFalse("Unpaid, unapproved user must NOT have Custom Import unlocked", isUnlocked)

        val snapshot = UserEntitlementService.resolve(
            wallet = customerWallet,
            hasOwnerClaim = false
        )
        assertFalse("Customer without entitlement hasCustomImportAccess must be false", snapshot.hasCustomImportAccess)
    }

    @Test
    fun test03_adminApprovalUnlocksCustomImportViaWalletAndEntitlement() {
        val customerWallet = UserWallet(
            userId = "customer_uid_101",
            email = "buyer@example.com",
            displayName = "Buyer",
            accountStatus = com.example.model.AccountApprovalStatus.APPROVED.id,
            hasCustomImportAccess = true,
            customImportUnlockedAtMs = 1718000000000L
        )

        val activeEntitlement = CustomImportEntitlement(
            active = true,
            productId = "custom_import",
            paymentStatus = "APPROVED",
            orderId = "ORD_IMPORT_999",
            approvedBy = "admin_reviewer_uid"
        )

        val isUnlockedViaWallet = OwnerEntitlementPolicy.isCustomImportUnlocked(
            wallet = customerWallet,
            hasCustomImportEntitlement = false,
            hasOwnerClaim = false
        )
        assertTrue("Wallet flag hasCustomImportAccess = true must unlock Custom Import", isUnlockedViaWallet)

        val isUnlockedViaEntitlement = OwnerEntitlementPolicy.isCustomImportUnlocked(
            wallet = null,
            hasCustomImportEntitlement = activeEntitlement.active,
            hasOwnerClaim = false
        )
        assertTrue("Active CustomImportEntitlement document must unlock Custom Import", isUnlockedViaEntitlement)

        val snapshot = UserEntitlementService.resolve(
            wallet = customerWallet,
            hasOwnerClaim = false
        )
        assertTrue("Snapshot for approved customer must reflect hasCustomImportAccess = true", snapshot.hasCustomImportAccess)
    }

    @Test
    fun test04_paymentRequestRejectionLeavesCustomImportLocked() {
        val pendingPayment = PaymentRequest(
            id = "pay_req_100",
            paymentRequestId = "pay_req_100",
            orderId = "ORD_IMP_100",
            userId = "cust_200",
            productType = PaymentProductType.CUSTOM_IMPORT.id,
            productName = "Custom Import Service",
            amountInr = 1000,
            utr = "123456789012",
            status = PaymentRequestStatus.REJECTED.id
        )

        val wallet = UserWallet(
            userId = "cust_200",
            hasCustomImportAccess = false
        )

        val isUnlocked = OwnerEntitlementPolicy.isCustomImportUnlocked(
            wallet = wallet,
            hasCustomImportEntitlement = false,
            hasOwnerClaim = false
        )
        assertFalse("Rejected payment request must NOT unlock Custom Import", isUnlocked)
    }

    @Test
    fun test05_customImportedEmblemDataModelIntegrity() {
        val emblem = CustomImportedEmblem(
            id = "emblem_12345",
            userId = "user_abc",
            name = "Corporate Logo",
            sourceUri = "content://media/picker/image/1",
            localFilePath = "/data/user/0/com.example/files/custom_emblems/emblem_12345.png",
            mimeType = "image/png",
            format = "PNG",
            width = 512,
            height = 512,
            sizeBytes = 48200L,
            backgroundColorHex = 0xFF070B19,
            preserveTransparency = true,
            scaleFactor = 1.15f,
            offsetX = 2f,
            offsetY = -1f,
            previewBase64 = "iVBORw0KGgoAAAANSUhEUg==",
            isActiveLauncherTarget = true
        )

        assertEquals("emblem_12345", emblem.id)
        assertEquals(512, emblem.width)
        assertEquals(512, emblem.height)
        assertTrue("Emblem preserveTransparency must be true", emblem.preserveTransparency)
        assertTrue("Emblem isActiveLauncherTarget must be true", emblem.isActiveLauncherTarget)
        assertEquals(1.15f, emblem.scaleFactor, 0.001f)
    }

    @Test
    fun test06_userWalletMaintainsCustomImportAccessAcrossRestarts() {
        val initialWallet = UserWallet(
            userId = "customer_uid_99",
            email = "user@example.com",
            hasCustomImportAccess = true,
            customImportUnlockedAtMs = 1719000000000L
        )

        val reloadedWallet = initialWallet.copy()
        assertTrue("Reloaded wallet must retain hasCustomImportAccess = true without re-charging", reloadedWallet.hasCustomImportAccess)
        assertEquals(1719000000000L, reloadedWallet.customImportUnlockedAtMs)
    }

    @Test
    fun test07_paymentProductTypeIdsMatchRequiredCommerceEnums() {
        assertEquals("custom_import", PaymentProductType.CUSTOM_IMPORT.id)
        assertEquals("custom_icon", PaymentProductType.CUSTOM_ICON.id)
        assertEquals("app_icon", PaymentProductType.APP_ICON.id)
    }

    @Test
    fun test08_customEmblemStatePersistenceAndRestoration() {
        val memoryStore = object : com.example.util.LauncherIconPrefsStore {
            val map = mutableMapOf<String, String>()
            override fun getString(key: String, defaultValue: String): String = map[key] ?: defaultValue
            override fun putState(activeIconId: String, lastAppliedOrderId: String, switchedAtMs: Long) {
                map[com.example.util.LauncherIconManager.KEY_ACTIVE_ICON_ID] = activeIconId
            }
            override fun putString(key: String, value: String) { map[key] = value }
            override fun remove(key: String) { map.remove(key) }
        }

        val fakeController = object : com.example.util.LauncherAliasStateController {
            val states = mutableMapOf<String, Int>()
            override fun getComponentEnabledSetting(packageName: String, className: String): Int =
                states["$packageName/$className"] ?: android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            override fun setComponentEnabledSetting(packageName: String, className: String, newState: Int, flags: Int) {
                states["$packageName/$className"] = newState
            }
        }

        val manager = com.example.util.LauncherIconManager("com.example", fakeController, memoryStore)

        // 1. Initially no custom emblem is active
        org.junit.Assert.assertNull(manager.getPersistedActiveCustomEmblemId())

        // 2. Set active custom emblem
        manager.setPersistedActiveCustomEmblem("emblem_999")
        assertEquals("emblem_999", manager.getPersistedActiveCustomEmblemId())

        // 3. Store and check previous icon ID
        manager.setPreviousIconId("icon_05")
        assertEquals("icon_05", manager.getPreviousIconId())

        // 4. Switching to catalog icon clears active custom emblem
        val ownerWallet = UserWallet(userId = "owner_uid", isOwner = true)
        val switchRes = manager.switchLauncherIcon("icon_02", ownerWallet, hasOwnerClaim = true)
        assertTrue(switchRes is com.example.util.LauncherIconSwitchResult.Activated)
        org.junit.Assert.assertNull("Activating catalog icon must clear active custom emblem", manager.getPersistedActiveCustomEmblemId())

        // 5. Restore previous icon switches back to saved previous icon
        val restored = manager.restorePreviousIcon(ownerWallet, hasOwnerClaim = true)
        assertTrue(restored is com.example.util.LauncherIconSwitchResult.Activated || restored is com.example.util.LauncherIconSwitchResult.AlreadyActive)
    }

    @Test
    fun test09_customEmblemDuplicateHandlingAndUniqueIdPreservation() {
        val existingList = listOf(
            CustomImportedEmblem(id = "emblem_1", name = "Brand Icon", localFilePath = "/path/1.png"),
            CustomImportedEmblem(id = "emblem_2", name = "Company Badge", localFilePath = "/path/2.png")
        )

        val inputName1 = "  brand icon  "
        val existingMatch = existingList.firstOrNull { it.name.equals(inputName1.trim(), ignoreCase = true) }
        org.junit.Assert.assertNotNull(existingMatch)
        assertEquals("emblem_1", existingMatch?.id)

        val inputNameNew = "Unique Startup Logo"
        val newMatch = existingList.firstOrNull { it.name.equals(inputNameNew.trim(), ignoreCase = true) }
        org.junit.Assert.assertNull(newMatch)
    }
}
