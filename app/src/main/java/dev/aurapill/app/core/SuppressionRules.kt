package dev.aurapill.app.core

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import dev.aurapill.app.data.AuraSettings
import java.time.LocalTime

object SuppressionRules {

    fun shouldShowOverlay(
        context: Context,
        windowContext: Context,
        settings: AuraSettings,
        packageName: String,
        isTestNotification: Boolean
    ): Boolean {
        if (!PermissionChecker.canDrawOverlays(context)) return false

        val powerManager = context.getSystemService(PowerManager::class.java)
        val asleepOrLocked = isAsleepOrLocked(context)

        if (isTestNotification) return true

        if (!settings.masterEnabled) return false
        if (packageName in settings.disabledPackages) return false

        if (settings.pauseInBatterySaver && powerManager.isPowerSaveMode) {
            return false
        }

        if (settings.respectDnd) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) {
                return false
            }
        }

        if (settings.quietHoursEnabled && isWithinQuietHours(
                nowMinutes = currentMinutesOfDay(),
                startMinutes = settings.quietStartMinutes,
                endMinutes = settings.quietEndMinutes
            )
        ) {
            return false
        }

        if (settings.onlyWhenScreenOff && !asleepOrLocked) return false

        if (!asleepOrLocked && settings.hideInFullscreen && DisplayGeometry.isLikelyFullscreen(windowContext)) {
            return false
        }

        return true
    }

    fun isAsleepOrLocked(context: Context): Boolean {
        return !context.getSystemService(PowerManager::class.java).isInteractive ||
            context.getSystemService(KeyguardManager::class.java).isKeyguardLocked
    }

    fun isWithinQuietHours(nowMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean {
        if (startMinutes == endMinutes) return false
        return if (startMinutes < endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {
            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
    }

    private fun currentMinutesOfDay(): Int {
        val now = LocalTime.now()
        return now.hour * 60 + now.minute
    }
}
