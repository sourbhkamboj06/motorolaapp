package dev.aurapill.app.data

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AuraSettings(
    val masterEnabled: Boolean = true,
    val pillDurationSec: Int = 4,
    val edgeLightingEnabled: Boolean = true,
    val edgeAutoColor: Boolean = true,
    val edgeCustomColorArgb: Int = 0xFF38BDF8.toInt(),
    val edgeSpeed: Float = 1.0f,
    val edgeThicknessDp: Int = 6,
    val edgeDurationSec: Int = 4,
    val respectDnd: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartMinutes: Int = 22 * 60,
    val quietEndMinutes: Int = 7 * 60,
    val hideInFullscreen: Boolean = true,
    val pauseInBatterySaver: Boolean = true,
    val disabledPackages: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val onlyWhenScreenOff: Boolean = true,
    val pocketMode: Boolean = true
)

object EdgeColorPresets {
    val swatches: List<Int> = listOf(
        0xFF38BDF8.toInt(),
        0xFF818CF8.toInt(),
        0xFF34D399.toInt(),
        0xFFFBBF24.toInt(),
        0xFFFB7185.toInt(),
        0xFFE879F9.toInt(),
        0xFFFFFFFF.toInt()
    )
}
