package dev.aurapill.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.auraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aurapill_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val PILL_DURATION_SEC = intPreferencesKey("pill_duration_sec")
        val EDGE_ENABLED = booleanPreferencesKey("edge_enabled")
        val EDGE_AUTO_COLOR = booleanPreferencesKey("edge_auto_color")
        val EDGE_CUSTOM_COLOR = intPreferencesKey("edge_custom_color")
        val EDGE_SPEED = floatPreferencesKey("edge_speed")
        val EDGE_THICKNESS_DP = intPreferencesKey("edge_thickness_dp")
        val EDGE_DURATION_SEC = intPreferencesKey("edge_duration_sec")
        val RESPECT_DND = booleanPreferencesKey("respect_dnd")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START_MIN = intPreferencesKey("quiet_start_min")
        val QUIET_END_MIN = intPreferencesKey("quiet_end_min")
        val HIDE_FULLSCREEN = booleanPreferencesKey("hide_fullscreen")
        val PAUSE_BATTERY_SAVER = booleanPreferencesKey("pause_battery_saver")
        val DISABLED_PACKAGES = stringSetPreferencesKey("disabled_packages")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONLY_SCREEN_OFF = booleanPreferencesKey("only_screen_off")
        val POCKET_MODE = booleanPreferencesKey("pocket_mode")
    }

    val settingsFlow: Flow<AuraSettings> = context.auraDataStore.data.map { prefs ->
        AuraSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
            pillDurationSec = (prefs[Keys.PILL_DURATION_SEC] ?: 4).coerceIn(2, 10),
            edgeLightingEnabled = prefs[Keys.EDGE_ENABLED] ?: true,
            edgeAutoColor = prefs[Keys.EDGE_AUTO_COLOR] ?: true,
            edgeCustomColorArgb = prefs[Keys.EDGE_CUSTOM_COLOR] ?: 0xFF38BDF8.toInt(),
            edgeSpeed = (prefs[Keys.EDGE_SPEED] ?: 1.0f).coerceIn(0.5f, 3.0f),
            edgeThicknessDp = (prefs[Keys.EDGE_THICKNESS_DP] ?: 6).coerceIn(3, 14),
            edgeDurationSec = (prefs[Keys.EDGE_DURATION_SEC] ?: 4).coerceIn(2, 10),
            respectDnd = prefs[Keys.RESPECT_DND] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_ENABLED] ?: false,
            quietStartMinutes = prefs[Keys.QUIET_START_MIN] ?: (22 * 60),
            quietEndMinutes = prefs[Keys.QUIET_END_MIN] ?: (7 * 60),
            hideInFullscreen = prefs[Keys.HIDE_FULLSCREEN] ?: true,
            pauseInBatterySaver = prefs[Keys.PAUSE_BATTERY_SAVER] ?: true,
            disabledPackages = prefs[Keys.DISABLED_PACKAGES] ?: emptySet(),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            onlyWhenScreenOff = prefs[Keys.ONLY_SCREEN_OFF] ?: true,
            pocketMode = prefs[Keys.POCKET_MODE] ?: true
        )
    }

    suspend fun setMasterEnabled(enabled: Boolean) = update { it[Keys.MASTER_ENABLED] = enabled }
    suspend fun setPillDurationSec(seconds: Int) = update { it[Keys.PILL_DURATION_SEC] = seconds.coerceIn(2, 10) }
    suspend fun setEdgeLightingEnabled(enabled: Boolean) = update { it[Keys.EDGE_ENABLED] = enabled }
    suspend fun setEdgeAutoColor(auto: Boolean) = update { it[Keys.EDGE_AUTO_COLOR] = auto }
    suspend fun setEdgeCustomColor(argb: Int) = update { it[Keys.EDGE_CUSTOM_COLOR] = argb }
    suspend fun setEdgeSpeed(speed: Float) = update { it[Keys.EDGE_SPEED] = speed.coerceIn(0.5f, 3.0f) }
    suspend fun setEdgeThicknessDp(dp: Int) = update { it[Keys.EDGE_THICKNESS_DP] = dp.coerceIn(3, 14) }
    suspend fun setEdgeDurationSec(seconds: Int) = update { it[Keys.EDGE_DURATION_SEC] = seconds.coerceIn(2, 10) }
    suspend fun setRespectDnd(enabled: Boolean) = update { it[Keys.RESPECT_DND] = enabled }
    suspend fun setQuietHoursEnabled(enabled: Boolean) = update { it[Keys.QUIET_ENABLED] = enabled }
    suspend fun setQuietHoursRange(startMin: Int, endMin: Int) = update {
        it[Keys.QUIET_START_MIN] = startMin.coerceIn(0, 1439)
        it[Keys.QUIET_END_MIN] = endMin.coerceIn(0, 1439)
    }
    suspend fun setHideInFullscreen(enabled: Boolean) = update { it[Keys.HIDE_FULLSCREEN] = enabled }
    suspend fun setPauseInBatterySaver(enabled: Boolean) = update { it[Keys.PAUSE_BATTERY_SAVER] = enabled }
    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.name }
    suspend fun setOnboardingCompleted(completed: Boolean) = update { it[Keys.ONBOARDING_COMPLETED] = completed }

    suspend fun setOnlyWhenScreenOff(enabled: Boolean) = update { it[Keys.ONLY_SCREEN_OFF] = enabled }
    suspend fun setPocketMode(enabled: Boolean) = update { it[Keys.POCKET_MODE] = enabled }

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean) = update { prefs ->
        val current = prefs[Keys.DISABLED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
        if (enabled) current.remove(packageName) else current.add(packageName)
        prefs[Keys.DISABLED_PACKAGES] = current
    }

    suspend fun setDisabledPackages(packages: Set<String>) = update { prefs ->
        prefs[Keys.DISABLED_PACKAGES] = packages
    }

    private suspend fun update(block: (MutablePreferences) -> Unit) {
        context.auraDataStore.edit(block)
    }
}
