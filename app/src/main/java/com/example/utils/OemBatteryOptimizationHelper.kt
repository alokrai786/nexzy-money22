package com.example.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.security.SecurePrefsProvider

/**
 * Detects Chinese and OEM customized Android skins (Xiaomi/MIUI/HyperOS, Oppo/ColorOS,
 * Vivo/FuntouchOS, Realme/RealmeUI, OnePlus/OxygenOS, Samsung/OneUI) that aggressively
 * kill background jobs and alarm broadcasts, and provides deep links to auto-start and
 * battery exemption screens.
 */
object OemBatteryOptimizationHelper {

    private const val PREF_NAME = "oem_battery_guide_prefs"
    private const val KEY_DISMISSED = "oem_guide_dismissed"

    enum class OemBrand(val displayName: String) {
        XIAOMI("Xiaomi / Redmi / POCO"),
        OPPO("Oppo"),
        VIVO("Vivo / iQOO"),
        REALME("Realme"),
        ONEPLUS("OnePlus"),
        SAMSUNG("Samsung"),
        OTHER("Android Standard")
    }

    fun detectOem(): OemBrand {
        val manufacturer = Build.MANUFACTURER.lowercase()
        return when {
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") -> OemBrand.XIAOMI
            manufacturer.contains("oppo") -> OemBrand.OPPO
            manufacturer.contains("vivo") || manufacturer.contains("iqoo") -> OemBrand.VIVO
            manufacturer.contains("realme") -> OemBrand.REALME
            manufacturer.contains("oneplus") -> OemBrand.ONEPLUS
            manufacturer.contains("samsung") -> OemBrand.SAMSUNG
            else -> OemBrand.OTHER
        }
    }

    fun isGuideDismissed(context: Context): Boolean {
        val prefs = SecurePrefsProvider.getSharedPreferences(context, PREF_NAME)
        return prefs.getBoolean(KEY_DISMISSED, false)
    }

    fun setGuideDismissed(context: Context, dismissed: Boolean = true) {
        val prefs = SecurePrefsProvider.getSharedPreferences(context, PREF_NAME)
        prefs.edit().putBoolean(KEY_DISMISSED, dismissed).apply()
    }

    fun shouldShowGuide(context: Context): Boolean {
        if (isGuideDismissed(context)) return false
        val brand = detectOem()
        return brand != OemBrand.OTHER
    }

    /**
     * Resolves the vendor-specific deep link to Auto-Start or Battery Optimization.
     * Falls back to system app details or ignore battery optimizations.
     */
    fun openOemSettings(context: Context): Boolean {
        val brand = detectOem()
        val packageName = context.packageName

        val intents = mutableListOf<Intent>()

        when (brand) {
            OemBrand.XIAOMI -> {
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
                    )
                )
            }
            OemBrand.OPPO -> {
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
                    )
                )
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
                    )
                )
            }
            OemBrand.VIVO -> {
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.PurviewTabActivity")
                    )
                )
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")
                    )
                )
            }
            OemBrand.REALME -> {
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")
                    )
                )
            }
            OemBrand.ONEPLUS -> {
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
                    )
                )
            }
            OemBrand.SAMSUNG -> {
                intents.add(
                    Intent().setComponent(
                        ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")
                    )
                )
            }
            OemBrand.OTHER -> {}
        }

        // Standard Android Battery Optimization Fallbacks
        intents.add(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        )
        intents.add(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
        )

        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (e: Exception) {
                // Try next intent
            }
        }
        return false
    }
}
