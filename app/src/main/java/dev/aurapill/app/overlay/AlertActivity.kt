package dev.aurapill.app.overlay

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import dev.aurapill.app.core.DisplayGeometry

/** Black screen shown when the phone is asleep or locked. Shows only icon, count and glow. */
class AlertActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    // Stay pure black until the system timeout puts the phone to sleep,
    // so the lock screen never lights up after the popup.
    private val goDark = Runnable {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = 0f }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            setOnClickListener { finish() }
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        render(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render(intent)
    }

    private fun render(intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return finish()
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
        val color = intent.getIntExtra(EXTRA_COLOR, Color.WHITE)
        val durationMs = intent.getLongExtra(EXTRA_DURATION, 4000L)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            setOnClickListener { finish() }
        }

        if (intent.getBooleanExtra(EXTRA_GLOW, true)) {
            root.addView(
                EdgeLightingView(
                    this,
                    DisplayGeometry.getScreenCornerRadii(this),
                    color,
                    intent.getIntExtra(EXTRA_THICKNESS, 6),
                    intent.getFloatExtra(EXTRA_SPEED, 1f)
                )
            )
        }

        val icon = runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull()
        val pill = NotificationPillView(
            context = this,
            appIcon = icon,
            labelText = label,
            accentColor = color,
            onTap = { unlockAndOpen(pkg) },
            onSwipeDismiss = { finish() }
        )
        root.addView(
            pill,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = DisplayGeometry.computePillPlacement(this@AlertActivity).topY }
        )

        setContentView(root)
        window.insetsController?.hide(WindowInsets.Type.systemBars())

        handler.removeCallbacks(goDark)
        handler.postDelayed(goDark, durationMs)
    }

    private fun unlockAndOpen(pkg: String) {
        handler.removeCallbacks(goDark)
        val keyguard = getSystemService(KeyguardManager::class.java)
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                finish()
            }

            override fun onDismissCancelled() = finish()

            override fun onDismissError() = finish()
        })
    }

    override fun onStop() {
        super.onStop()
        // Once asleep, close so the next notification can wake the screen again
        if (!getSystemService(PowerManager::class.java).isInteractive) finish()
    }

    override fun onDestroy() {
        handler.removeCallbacks(goDark)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PACKAGE = "pkg"
        const val EXTRA_LABEL = "label"
        const val EXTRA_COLOR = "color"
        const val EXTRA_DURATION = "duration"
        const val EXTRA_GLOW = "glow"
        const val EXTRA_THICKNESS = "thickness"
        const val EXTRA_SPEED = "speed"
    }
}
