package dev.aurapill.app.ui

import android.app.Application
import android.app.LocaleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.LocaleList
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.aurapill.app.core.PermissionChecker
import dev.aurapill.app.data.AuraSettings
import dev.aurapill.app.data.SettingsRepository
import dev.aurapill.app.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

data class PermissionStatus(
    val notificationListenerGranted: Boolean = false,
    val overlayGranted: Boolean = false
) {
    val allRequiredGranted: Boolean
        get() = notificationListenerGranted && overlayGranted
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    val settings: StateFlow<AuraSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuraSettings()
    )

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _currentLanguageTag = MutableStateFlow(readLanguageTag())
    val currentLanguageTag: StateFlow<String> = _currentLanguageTag.asStateFlow()

    init {
        loadInstalledApps()
    }

    fun refreshPermissions() {
        _permissions.value = readPermissions()
    }

    fun setLanguage(tag: String) {
        val localeManager = getApplication<Application>().getSystemService(LocaleManager::class.java)
        localeManager.applicationLocales = LocaleList.forLanguageTags(tag)
        _currentLanguageTag.value = tag
    }

    fun setMasterEnabled(v: Boolean) = launch { repository.setMasterEnabled(v) }
    fun setPillDurationSec(v: Int) = launch { repository.setPillDurationSec(v) }
    fun setEdgeLightingEnabled(v: Boolean) = launch { repository.setEdgeLightingEnabled(v) }
    fun setEdgeAutoColor(v: Boolean) = launch { repository.setEdgeAutoColor(v) }
    fun setEdgeCustomColor(v: Int) = launch { repository.setEdgeCustomColor(v) }
    fun setEdgeSpeed(v: Float) = launch { repository.setEdgeSpeed(v) }
    fun setEdgeThicknessDp(v: Int) = launch { repository.setEdgeThicknessDp(v) }
    fun setEdgeDurationSec(v: Int) = launch { repository.setEdgeDurationSec(v) }
    fun setRespectDnd(v: Boolean) = launch { repository.setRespectDnd(v) }
    fun setQuietHoursEnabled(v: Boolean) = launch { repository.setQuietHoursEnabled(v) }
    fun setQuietHoursRange(start: Int, end: Int) = launch { repository.setQuietHoursRange(start, end) }
    fun setHideInFullscreen(v: Boolean) = launch { repository.setHideInFullscreen(v) }
    fun setPauseInBatterySaver(v: Boolean) = launch { repository.setPauseInBatterySaver(v) }
    fun setOnlyWhenScreenOff(v: Boolean) = launch { repository.setOnlyWhenScreenOff(v) }
    fun setPocketMode(v: Boolean) = launch { repository.setPocketMode(v) }
    fun setThemeMode(v: ThemeMode) = launch { repository.setThemeMode(v) }
    fun setOnboardingCompleted(v: Boolean) = launch { repository.setOnboardingCompleted(v) }
    fun setPackageEnabled(pkg: String, enabled: Boolean) = launch { repository.setPackageEnabled(pkg, enabled) }

    fun enableAllApps() = launch {
        repository.setDisabledPackages(emptySet())
    }

    fun disableAllApps() = launch {
        val allPkgs = _installedApps.value.map { it.packageName }.toSet()
        repository.setDisabledPackages(allPkgs)
    }

    private fun readPermissions(): PermissionStatus {
        val app = getApplication<Application>()
        return PermissionStatus(
            notificationListenerGranted = PermissionChecker.isNotificationListenerEnabled(app),
            overlayGranted = PermissionChecker.canDrawOverlays(app)
        )
    }

    private fun readLanguageTag(): String {
        val localeManager = getApplication<Application>().getSystemService(LocaleManager::class.java)
        val locales = localeManager.applicationLocales
        return if (!locales.isEmpty && locales.get(0).language == "hi") "hi" else "en"
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val pm = app.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )

            val items = resolved
                .mapNotNull { it.activityInfo?.packageName }
                .distinct()
                .filter { it != app.packageName }
                .mapNotNull { pkg ->
                    runCatching {
                        val info = pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                        val label = pm.getApplicationLabel(info).toString()
                        val drawable = pm.getApplicationIcon(info)
                        val iconBitmap = drawableToImageBitmap(drawable)
                        InstalledAppItem(pkg, label, iconBitmap)
                    }.getOrNull()
                }
                .sortedBy { it.label.lowercase() }

            _installedApps.value = items
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        val size = 72
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
