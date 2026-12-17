package dev.aurapill.app.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

data class OemBatteryGuidance(
    val brandLabel: String,
    val stepsEnglish: String,
    val stepsHindi: String
)

object OemBatteryHelper {

    fun getGuidance(): OemBatteryGuidance {
        return when (Build.MANUFACTURER.lowercase()) {
            "samsung" -> OemBatteryGuidance(
                brandLabel = "Samsung",
                stepsEnglish = "1. Open App Info → Battery → select Unrestricted.\n2. Device Care → Battery → Background usage limits → add AuraPill to Never auto sleeping apps.",
                stepsHindi = "1. ऐप जानकारी → बैटरी → Unrestricted चुनें।\n2. Device Care → Battery → Background usage limits → AuraPill को Never auto sleeping apps में जोड़ें।"
            )
            "xiaomi", "redmi", "poco" -> OemBatteryGuidance(
                brandLabel = "Xiaomi / HyperOS",
                stepsEnglish = "1. Enable Background Autostart for AuraPill.\n2. App Info → Battery saver → select No restrictions.\n3. Lock AuraPill in Recents if the listener stops.",
                stepsHindi = "1. AuraPill के लिए Background Autostart चालू करें।\n2. ऐप जानकारी → Battery saver → No restrictions चुनें।\n3. यदि सेवा रुके तो Recents में ऐप को लॉक करें।"
            )
            "vivo", "iqoo" -> OemBatteryGuidance(
                brandLabel = "Vivo / iQOO",
                stepsEnglish = "1. App Info → Battery → select Unrestricted / High background power consumption.\n2. iManager → App Manager → Autostart → enable AuraPill.",
                stepsHindi = "1. ऐप जानकारी → बैटरी → Unrestricted / High background power consumption चुनें।\n2. iManager → App Manager → Autostart → AuraPill चालू करें।"
            )
            "oppo", "realme", "oneplus" -> OemBatteryGuidance(
                brandLabel = "Oppo / Realme / OnePlus",
                stepsEnglish = "1. App Info → Battery usage → enable Allow background activity and Allow auto-launch.\n2. Disable Pause app activity if unused.",
                stepsHindi = "1. ऐप जानकारी → Battery usage → Allow background activity और Allow auto-launch चालू करें।\n2. Pause app activity if unused बंद करें।"
            )
            else -> OemBatteryGuidance(
                brandLabel = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
                stepsEnglish = "1. Open App Info → App battery usage → allow background usage (Unrestricted).\n2. Ensure Pause app activity if unused is turned off.",
                stepsHindi = "1. ऐप जानकारी → App battery usage → Unrestricted (बैकग्राउंड उपयोग की अनुमति) चुनें।\n2. Pause app activity if unused बंद रखें।"
            )
        }
    }

    fun openOemBatterySettings(context: Context) {
        val candidates = when (Build.MANUFACTURER.lowercase()) {
            "xiaomi", "redmi", "poco" -> listOf(
                componentIntent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                componentIntent("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
            )
            "vivo", "iqoo" -> listOf(
                componentIntent("com.iqoo.powersaving", "com.iqoo.powersaving.PowerSavingManagerActivity"),
                componentIntent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
            )
            "oppo", "realme", "oneplus" -> listOf(
                componentIntent("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity")
            )
            "samsung" -> listOf(
                componentIntent("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")
            )
            else -> emptyList()
        }

        for (intent in candidates) {
            if (tryStartActivity(context, intent)) return
        }

        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(context, batteryListIntent)) {
            tryStartActivity(context, PermissionChecker.appDetailsSettingsIntent(context))
        }
    }

    private fun componentIntent(pkg: String, cls: String): Intent {
        return Intent().apply {
            component = ComponentName(pkg, cls)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
