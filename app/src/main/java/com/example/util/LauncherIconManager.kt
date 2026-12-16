package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.model.AppIconCatalog
import com.example.model.CustomImportedEmblem
import com.example.model.IconEntitlement
import com.example.model.OwnerEntitlementPolicy
import com.example.model.UserWallet

/**
 * Structured result of a real Android launcher icon switch via PackageManager activity-alias.
 */
sealed class LauncherIconSwitchResult {
    data class Activated(
        val iconId: String,
        val aliasClassName: String,
        val iconName: String
    ) : LauncherIconSwitchResult()

    data class AlreadyActive(
        val iconId: String,
        val aliasClassName: String,
        val iconName: String
    ) : LauncherIconSwitchResult()

    data class Denied(val reason: String) : LauncherIconSwitchResult()

    data class Failed(
        val iconId: String,
        val reason: String
    ) : LauncherIconSwitchResult()
}

/**
 * Structured result of applying a user's custom emblem via Android shortcut or in-app branding.
 */
sealed class CustomEmblemApplyResult {
    data class ShortcutPinned(
        val emblemId: String,
        val emblemName: String,
        val message: String
    ) : CustomEmblemApplyResult()

    data class InAppApplied(
        val emblemId: String,
        val emblemName: String,
        val message: String
    ) : CustomEmblemApplyResult()

    data class Failed(
        val emblemId: String,
        val reason: String
    ) : CustomEmblemApplyResult()
}

/**
 * Abstraction over Android PackageManager component switching so real runtime switching and
 * JVM / Robolectric tests share the exact same atomic single-alias enforcement logic.
 */
interface LauncherAliasStateController {
    fun getComponentEnabledSetting(packageName: String, className: String): Int
    fun setComponentEnabledSetting(packageName: String, className: String, newState: Int, flags: Int)
}

class AndroidPackageManagerAliasController(
    private val packageManager: PackageManager
) : LauncherAliasStateController {
    override fun getComponentEnabledSetting(packageName: String, className: String): Int {
        return packageManager.getComponentEnabledSetting(ComponentName(packageName, className))
    }

    override fun setComponentEnabledSetting(
        packageName: String,
        className: String,
        newState: Int,
        flags: Int
    ) {
        packageManager.setComponentEnabledSetting(
            ComponentName(packageName, className),
            newState,
            flags
        )
    }
}

interface LauncherIconPrefsStore {
    fun getString(key: String, defaultValue: String): String
    fun putState(activeIconId: String, lastAppliedOrderId: String, switchedAtMs: Long)
    fun putString(key: String, value: String) {}
    fun remove(key: String) {}
}

class AndroidSharedPrefsIconStore(
    private val context: Context,
    private val prefsName: String
) : LauncherIconPrefsStore {
    private val prefs by lazy {
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    }

    override fun getString(key: String, defaultValue: String): String =
        prefs.getString(key, defaultValue).orEmpty().ifBlank { defaultValue }

    override fun putState(activeIconId: String, lastAppliedOrderId: String, switchedAtMs: Long) {
        prefs.edit()
            .putString(LauncherIconManager.KEY_ACTIVE_ICON_ID, activeIconId)
            .apply {
                if (lastAppliedOrderId.isNotBlank()) {
                    putString(LauncherIconManager.KEY_LAST_APPLIED_ORDER_ID, lastAppliedOrderId)
                }
            }
            .putLong(LauncherIconManager.KEY_LAST_SWITCH_MS, switchedAtMs)
            .apply()
    }

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

/**
 * Manages real Android home-screen / app-drawer launcher icon switching across all 50
 * declared `<activity-alias>` components (`com.example.LauncherIcon01` .. `com.example.LauncherIcon50`).
 *
 * Guarantees:
 * 1. Verifies backend entitlement (Owner Master OR active verified entitlement / ownedIconIds)
 *    BEFORE touching PackageManager.
 * 2. Enables the target alias FIRST with `PackageManager.DONT_KILL_APP`, then disables every
 *    other alias so there is never a zero-icon gap and never duplicate launcher icons.
 * 3. Persists the active icon & applied order ID in SharedPreferences so restarts preserve
 *    the user's active icon and prevent redundant switches.
 * 4. Fails gracefully on launcher/device exceptions without deleting app data or revoking
 *    user entitlement, enabling safe retry.
 */
class LauncherIconManager(
    private val appPackageName: String,
    private val controller: LauncherAliasStateController,
    private val prefsStore: LauncherIconPrefsStore
) {
    constructor(
        context: Context,
        controller: LauncherAliasStateController =
            AndroidPackageManagerAliasController(context.packageManager)
    ) : this(
        appPackageName = context.packageName,
        controller = controller,
        prefsStore = AndroidSharedPrefsIconStore(context.applicationContext ?: context, PREFS_NAME)
    )

    fun getPersistedActiveIconId(): String {
        val saved = prefsStore.getString(KEY_ACTIVE_ICON_ID, DEFAULT_ICON_ID).trim().lowercase()
        return if (aliasClassNameForIconId(saved) != null) saved else DEFAULT_ICON_ID
    }

    fun getLastAppliedOrderId(): String {
        return prefsStore.getString(KEY_LAST_APPLIED_ORDER_ID, "")
    }

    fun resolveCurrentlyEnabledIconId(): String {
        val pkg = appPackageName
        for (icon in AppIconCatalog.allIcons) {
            val alias = aliasClassNameForIconId(icon.id) ?: continue
            val state = runCatching { controller.getComponentEnabledSetting(pkg, alias) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return icon.id
            }
        }
        return getPersistedActiveIconId()
    }

    /**
     * Authoritative entitlement check before switching the Android launcher icon.
     */
    fun isIconEntitled(
        iconId: String,
        wallet: UserWallet?,
        entitlements: List<IconEntitlement> = emptyList(),
        hasOwnerClaim: Boolean = false
    ): Boolean {
        val normalized = iconId.trim().lowercase()
        if (aliasClassNameForIconId(normalized) == null) return false
        if (normalized == DEFAULT_ICON_ID) return true
        if (OwnerEntitlementPolicy.isIconUnlocked(normalized, wallet, hasOwnerClaim)) return true
        return entitlements.any {
            it.iconId.equals(normalized, ignoreCase = true) &&
                it.status.equals("ACTIVE", ignoreCase = true)
        }
    }

    /**
     * Switches the actual Android launcher icon via `<activity-alias>` components.
     * Preserves all app data and prevents duplicate launcher icons.
     */
    fun switchLauncherIcon(
        targetIconId: String,
        wallet: UserWallet?,
        entitlements: List<IconEntitlement> = emptyList(),
        hasOwnerClaim: Boolean = false,
        orderId: String = "",
        forceReapply: Boolean = false
    ): LauncherIconSwitchResult {
        val normalized = targetIconId.trim().lowercase()
        val targetSpec = AppIconCatalog.findById(normalized)
            ?: return LauncherIconSwitchResult.Failed(normalized, "Icon '$targetIconId' is not in the supported 50-icon catalog.")
        val targetAlias = aliasClassNameForIconId(normalized)
            ?: return LauncherIconSwitchResult.Failed(normalized, "No launcher alias registered for '$targetIconId'.")

        if (!isIconEntitled(normalized, wallet, entitlements, hasOwnerClaim)) {
            return LauncherIconSwitchResult.Denied(
                "Icon #${targetSpec.number} (${targetSpec.name}) is locked. Verified payment and Administrator approval are required before activation."
            )
        }

        val pkg = appPackageName
        val currentState = runCatching {
            controller.getComponentEnabledSetting(pkg, targetAlias)
        }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

        val alreadyExplicitlyEnabled = currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (normalized == DEFAULT_ICON_ID &&
                currentState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT &&
                getPersistedActiveIconId() == DEFAULT_ICON_ID)

        if (alreadyExplicitlyEnabled && !forceReapply && countEnabledAliases(pkg) <= 1) {
            persistActiveIcon(normalized, orderId)
            return LauncherIconSwitchResult.AlreadyActive(normalized, targetAlias, targetSpec.name)
        }

        val currentActive = resolveCurrentlyEnabledIconId()
        if (currentActive != normalized) {
            setPreviousIconId(currentActive)
        }
        clearPersistedActiveCustomEmblem()

        return try {
            // Step 1: Enable the target alias FIRST with DONT_KILL_APP so the launcher never sees 0 active entry points.
            controller.setComponentEnabledSetting(
                packageName = pkg,
                className = targetAlias,
                newState = PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                flags = PackageManager.DONT_KILL_APP
            )

            // Step 2: Explicitly disable all other 49 aliases so Android NEVER displays duplicate app icons.
            for (alias in allAliasClassNames) {
                if (alias == targetAlias) continue
                val existingState = runCatching {
                    controller.getComponentEnabledSetting(pkg, alias)
                }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                if (existingState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    controller.setComponentEnabledSetting(
                        packageName = pkg,
                        className = alias,
                        newState = PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        flags = PackageManager.DONT_KILL_APP
                    )
                }
            }

            persistActiveIcon(normalized, orderId)
            LauncherIconSwitchResult.Activated(
                iconId = normalized,
                aliasClassName = targetAlias,
                iconName = targetSpec.name
            )
        } catch (e: Throwable) {
            runCatching { Log.e(TAG, "Failed to switch launcher icon to $normalized: ${e.message}", e) }
            LauncherIconSwitchResult.Failed(
                iconId = normalized,
                reason = e.message ?: "Android launcher rejected icon switch. Your entitlement is preserved — tap Retry Activation."
            )
        }
    }

    fun getPersistedActiveCustomEmblemId(): String? {
        val id = prefsStore.getString(KEY_ACTIVE_CUSTOM_EMBLEM_ID, "")
        return id.ifBlank { null }
    }

    fun setPersistedActiveCustomEmblem(emblemId: String) {
        prefsStore.putString(KEY_ACTIVE_CUSTOM_EMBLEM_ID, emblemId)
    }

    fun clearPersistedActiveCustomEmblem() {
        prefsStore.remove(KEY_ACTIVE_CUSTOM_EMBLEM_ID)
    }

    fun getPreviousIconId(): String {
        return prefsStore.getString(KEY_PREVIOUS_ICON_ID, DEFAULT_ICON_ID)
    }

    fun setPreviousIconId(iconId: String) {
        if (iconId.isNotBlank()) {
            prefsStore.putString(KEY_PREVIOUS_ICON_ID, iconId)
        }
    }

    /**
     * Executes real Android launcher shortcut pinning or in-app custom branding for user-imported emblems.
     */
    fun applyCustomEmblem(
        context: Context,
        emblem: CustomImportedEmblem,
        bitmap: Bitmap
    ): CustomEmblemApplyResult {
        return try {
            val currentActive = resolveCurrentlyEnabledIconId()
            setPreviousIconId(currentActive)
            setPersistedActiveCustomEmblem(emblem.id)

            if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                val shortcutIntent = Intent(context, com.example.MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val shortcutInfo = ShortcutInfoCompat.Builder(context, "custom_emblem_shortcut_${emblem.id}")
                    .setShortLabel("Aerovant AI")
                    .setLongLabel("Aerovant AI")
                    .setIcon(IconCompat.createWithBitmap(bitmap))
                    .setIntent(shortcutIntent)
                    .build()

                val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
                if (requested) {
                    CustomEmblemApplyResult.ShortcutPinned(
                        emblemId = emblem.id,
                        emblemName = emblem.name,
                        message = "Custom emblem '${emblem.name}' applied! Home Screen launcher shortcut requested. (Note: Under Android architecture, custom images are placed as Home Screen shortcuts; root APK icon packages require compiled builds)."
                    )
                } else {
                    CustomEmblemApplyResult.InAppApplied(
                        emblemId = emblem.id,
                        emblemName = emblem.name,
                        message = "Custom emblem '${emblem.name}' applied as active in-app emblem. (System launcher shortcut request was deferred)."
                    )
                }
            } else {
                CustomEmblemApplyResult.InAppApplied(
                    emblemId = emblem.id,
                    emblemName = emblem.name,
                    message = "Custom emblem '${emblem.name}' applied as active in-app emblem. (Current launcher does not support pinned shortcuts; permanent root APK replacement requires a compiled build)."
                )
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Error applying custom emblem ${emblem.id}: ${e.message}", e)
            CustomEmblemApplyResult.Failed(
                emblemId = emblem.id,
                reason = "Failed to apply custom emblem: ${e.message ?: "Unknown error"}"
            )
        }
    }

    fun restorePreviousIcon(
        wallet: UserWallet?,
        entitlements: List<IconEntitlement> = emptyList(),
        hasOwnerClaim: Boolean = false
    ): LauncherIconSwitchResult {
        clearPersistedActiveCustomEmblem()
        val prevIcon = getPreviousIconId().ifBlank { DEFAULT_ICON_ID }
        return switchLauncherIcon(
            targetIconId = prevIcon,
            wallet = wallet,
            entitlements = entitlements,
            hasOwnerClaim = hasOwnerClaim,
            forceReapply = true
        )
    }

    fun countEnabledAliases(packageName: String = appPackageName): Int {
        var count = 0
        for (alias in allAliasClassNames) {
            val state = runCatching {
                controller.getComponentEnabledSetting(packageName, alias)
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            val isDefaultEnabled = alias == DEFAULT_ALIAS_CLASS && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || isDefaultEnabled) {
                count++
            }
        }
        return count
    }

    private fun persistActiveIcon(iconId: String, orderId: String) {
        runCatching {
            prefsStore.putState(iconId, orderId, System.currentTimeMillis())
        }
    }

    companion object {
        private const val TAG = "LauncherIconManager"
        private const val PREFS_NAME = "aerovant_launcher_icon_prefs"
        internal const val KEY_ACTIVE_ICON_ID = "active_launcher_icon_id"
        internal const val KEY_LAST_APPLIED_ORDER_ID = "last_applied_order_id"
        internal const val KEY_LAST_SWITCH_MS = "last_switch_timestamp_ms"
        internal const val KEY_ACTIVE_CUSTOM_EMBLEM_ID = "active_custom_emblem_id"
        internal const val KEY_PREVIOUS_ICON_ID = "previous_launcher_icon_id"

        const val DEFAULT_ICON_ID = "icon_01"
        const val DEFAULT_ALIAS_CLASS = "com.example.LauncherIcon01"

        val allAliasClassNames: List<String> = (1..50).map { num ->
            "com.example.LauncherIcon${num.toString().padStart(2, '0')}"
        }

        fun aliasClassNameForIconId(iconId: String?): String? {
            if (iconId.isNullOrBlank()) return null
            val match = Regex("^icon_(\\d{2})$", RegexOption.IGNORE_CASE).matchEntire(iconId.trim())
                ?: return null
            val num = match.groupValues[1].toIntOrNull() ?: return null
            if (num !in 1..50) return null
            return "com.example.LauncherIcon${num.toString().padStart(2, '0')}"
        }
    }
}
