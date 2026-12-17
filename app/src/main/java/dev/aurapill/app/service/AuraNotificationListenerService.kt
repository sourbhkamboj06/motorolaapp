package dev.aurapill.app.service

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.aurapill.app.core.SuppressionRules
import dev.aurapill.app.core.TestNotificationHelper
import dev.aurapill.app.data.AuraSettings
import dev.aurapill.app.data.NotificationStateStore
import dev.aurapill.app.data.SettingsRepository
import dev.aurapill.app.overlay.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Privacy-strict NotificationListenerService.
 * NEVER accesses sbn.notification.extras, tickerText, title, or message body.
 * Uses only package name, id, hashed key, timestamp, flags and channel importance.
 */
class AuraNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var overlayController: OverlayController
    private lateinit var settingsRepository: SettingsRepository

    @Volatile
    private var latestSettings: AuraSettings? = null

    override fun onCreate() {
        super.onCreate()
        overlayController = OverlayController(this)
        settingsRepository = SettingsRepository(applicationContext)

        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                latestSettings = settings
                if (!settings.masterEnabled) {
                    overlayController.hideAll()
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val pkg = sbn.packageName ?: return
        val isTest = pkg == packageName && sbn.id == TestNotificationHelper.TEST_NOTIFICATION_ID

        if (pkg == packageName && !isTest) return
        val flags = sbn.notification.flags
        val isOngoing = sbn.isOngoing ||
            (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isOngoing || isGroupSummary) return

        // Wait for saved settings so muted apps never slip through at startup
        val settings = latestSettings ?: return

        // Skip silent notifications
        val ranking = NotificationListenerService.Ranking()
        if (!isTest && currentRanking?.getRanking(sbn.key, ranking) == true &&
            ranking.importance < NotificationManager.IMPORTANCE_DEFAULT
        ) return

        val keyHash = sbn.key.hashCode()
        val whenMs = sbn.notification.`when`
        val onlyAlertOnce = (flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0
        if (!isTest && NotificationStateStore.isRepeat(pkg, keyHash, whenMs, onlyAlertOnce)) return
        val allowed = SuppressionRules.shouldShowOverlay(
            context = this,
            windowContext = overlayController.getOverlayContext(),
            settings = settings,
            packageName = pkg,
            isTestNotification = isTest
        )
        if (!allowed) return

        val groupedState = NotificationStateStore.recordNotification(
            packageName = pkg,
            keyHash = keyHash,
            whenMs = whenMs
        )
        overlayController.showNotification(groupedState, settings)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (NotificationStateStore.removeNotification(pkg, sbn.key.hashCode())) {
            overlayController.hideAll()
        }
    }

    override fun onListenerDisconnected() {
        overlayController.hideAll()
        NotificationStateStore.clearAll()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        overlayController.hideAll()
        NotificationStateStore.clearAll()
        serviceScope.cancel()
        super.onDestroy()
    }
}
