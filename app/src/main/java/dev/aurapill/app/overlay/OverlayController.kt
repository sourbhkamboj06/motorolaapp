package dev.aurapill.app.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import dev.aurapill.app.R
import dev.aurapill.app.core.AppColorExtractor
import dev.aurapill.app.core.DisplayGeometry
import dev.aurapill.app.core.SuppressionRules
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import dev.aurapill.app.data.AuraSettings
import dev.aurapill.app.data.NotificationStateStore

class OverlayController(private val serviceContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowContext: Context by lazy { createOverlayWindowContext() }
    private val windowManager: WindowManager by lazy {
        windowContext.getSystemService(WindowManager::class.java)
    }

    private var pillView: NotificationPillView? = null
    private var edgeView: EdgeLightingView? = null

    private val hidePillRunnable = Runnable { removePillInternal() }
    private val hideEdgeRunnable = Runnable { removeEdgeInternal() }

    fun getOverlayContext(): Context = windowContext

    fun showNotification(
        alertState: NotificationStateStore.GroupedAlertState,
        settings: AuraSettings
    ) {
        mainHandler.post {
            val packageName = alertState.latestPackageName
            val appIcon = runCatching {
                serviceContext.packageManager.getApplicationIcon(packageName)
            }.getOrNull()

            val accentColor = if (settings.edgeAutoColor) {
                AppColorExtractor.extractAccentColor(appIcon, settings.edgeCustomColorArgb)
            } else {
                settings.edgeCustomColorArgb
            }

            val baseText = serviceContext.resources.getQuantityString(
                R.plurals.pill_new_messages,
                alertState.totalMessagesCount,
                alertState.totalMessagesCount
            )
            val labelText = if (alertState.activeAppsCount > 1) {
                serviceContext.getString(
                    R.string.pill_grouped_suffix,
                    baseText,
                    alertState.activeAppsCount
                )
            } else {
                baseText
            }

            if (SuppressionRules.isAsleepOrLocked(serviceContext)) {
                val intent = Intent(serviceContext, AlertActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(AlertActivity.EXTRA_PACKAGE, packageName)
                    .putExtra(AlertActivity.EXTRA_LABEL, labelText)
                    .putExtra(AlertActivity.EXTRA_COLOR, accentColor)
                    .putExtra(
                        AlertActivity.EXTRA_DURATION,
                        maxOf(settings.pillDurationSec, settings.edgeDurationSec) * 1000L
                    )
                    .putExtra(AlertActivity.EXTRA_GLOW, settings.edgeLightingEnabled)
                    .putExtra(AlertActivity.EXTRA_THICKNESS, settings.edgeThicknessDp)
                    .putExtra(AlertActivity.EXTRA_SPEED, settings.edgeSpeed)
                removePillInternal()
                removeEdgeInternal()
                runIfUncovered(settings.pocketMode) {
                    runCatching { serviceContext.startActivity(intent) }
                }
                return@post
            }

            showOrUpdatePill(
                packageName = packageName,
                appIcon = appIcon,
                labelText = labelText,
                accentColor = accentColor,
                durationMs = settings.pillDurationSec * 1000L
            )

            if (settings.edgeLightingEnabled) {
                showEdgeGlow(
                    accentColor = accentColor,
                    thicknessDp = settings.edgeThicknessDp,
                    speedMultiplier = settings.edgeSpeed,
                    durationMs = settings.edgeDurationSec * 1000L
                )
            }
        }
    }

    /** Reads the proximity sensor once. Shows anyway if the sensor is missing or silent. */
    private fun runIfUncovered(pocketMode: Boolean, show: () -> Unit) {
        val sensors = serviceContext.getSystemService(SensorManager::class.java)
        val proximity = sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (!pocketMode || proximity == null) {
            show()
            return
        }

        val wakeLock = serviceContext.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "aurapill:pocket")
        wakeLock.acquire(2_000L)

        var done = false
        lateinit var listener: SensorEventListener
        lateinit var fallback: Runnable
        fun finishCheck(covered: Boolean) {
            if (done) return
            done = true
            sensors.unregisterListener(listener)
            mainHandler.removeCallbacks(fallback)
            if (!covered) show()
            if (wakeLock.isHeld) wakeLock.release()
        }
        listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                finishCheck(event.values[0] < minOf(proximity.maximumRange, 5f))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        fallback = Runnable { finishCheck(false) }
        sensors.registerListener(listener, proximity, SensorManager.SENSOR_DELAY_FASTEST, mainHandler)
        mainHandler.postDelayed(fallback, 500L)
    }

    fun hideAll() {
        mainHandler.post {
            removePillInternal()
            removeEdgeInternal()
        }
    }

    private fun showOrUpdatePill(
        packageName: String,
        appIcon: Drawable?,
        labelText: String,
        accentColor: Int,
        durationMs: Long
    ) {
        mainHandler.removeCallbacks(hidePillRunnable)
        removePillInternal()

        val placement = DisplayGeometry.computePillPlacement(windowContext)
        val pill = NotificationPillView(
            context = windowContext,
            appIcon = appIcon,
            labelText = labelText,
            accentColor = accentColor,
            onTap = {
                openSourceApp(packageName)
                NotificationStateStore.clearPackage(packageName)
                removePillInternal()
                removeEdgeInternal()
            },
            onSwipeDismiss = {
                NotificationStateStore.clearAll()
                removePillInternal()
                removeEdgeInternal()
            }
        )

        val horizontalOffsetFromCenter = placement.anchorCenterX - (placement.screenWidth / 2)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = horizontalOffsetFromCenter
            y = placement.topY
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }

        pill.alpha = 0f
        pill.scaleX = 0.88f
        pill.scaleY = 0.88f

        runCatching {
            windowManager.addView(pill, params)
            pillView = pill
            pill.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(180L)
                .start()
            mainHandler.postDelayed(hidePillRunnable, durationMs)
        }
    }

    private fun showEdgeGlow(
        accentColor: Int,
        thicknessDp: Int,
        speedMultiplier: Float,
        durationMs: Long
    ) {
        mainHandler.removeCallbacks(hideEdgeRunnable)
        removeEdgeInternal()

        val cornerRadii = DisplayGeometry.getScreenCornerRadii(windowContext)
        val glowView = EdgeLightingView(
            context = windowContext,
            cornerRadii = cornerRadii,
            glowColor = accentColor,
            thicknessDp = thicknessDp,
            speedMultiplier = speedMultiplier
        )

        val maxTouchPassthroughOpacity = serviceContext
            .getSystemService(InputManager::class.java)
            ?.maximumObscuringOpacityForTouch ?: 0.8f

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            alpha = minOf(0.8f, maxTouchPassthroughOpacity)
            // Cover the whole screen, including behind the navigation bar
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }

        runCatching {
            windowManager.addView(glowView, params)
            edgeView = glowView
            mainHandler.postDelayed(hideEdgeRunnable, durationMs)
        }
    }

    private fun openSourceApp(packageName: String) {
        val launchIntent = serviceContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        )
        runCatching { serviceContext.startActivity(launchIntent) }
    }

    private fun removePillInternal() {
        mainHandler.removeCallbacks(hidePillRunnable)
        removeViewSafe(pillView)
        pillView = null
    }

    private fun removeEdgeInternal() {
        mainHandler.removeCallbacks(hideEdgeRunnable)
        removeViewSafe(edgeView)
        edgeView = null
    }

    private fun removeViewSafe(view: View?) {
        if (view != null && view.isAttachedToWindow) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
    }

    private fun createOverlayWindowContext(): Context {
        val displayManager = serviceContext.getSystemService(DisplayManager::class.java)
        val defaultDisplay = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        return serviceContext
            .createDisplayContext(defaultDisplay)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    }
}
