package dev.aurapill.app.core

import android.content.Context
import android.view.RoundedCorner
import android.view.WindowInsets
import android.view.WindowManager

data class PillPlacement(
    val anchorCenterX: Int,
    val topY: Int,
    val screenWidth: Int
)

data class CornerRadiiPx(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float
)

object DisplayGeometry {

    fun computePillPlacement(windowContext: Context): PillPlacement {
        val wm = windowContext.getSystemService(WindowManager::class.java)
        val metrics = wm.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets
        val cutout = insets.displayCutout
        val density = windowContext.resources.displayMetrics.density
        val gapBelowCutoutPx = (8f * density).toInt()

        val statusBarTop = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        val cutoutTopRect = cutout?.boundingRectTop

        val topY = if (cutout != null && cutout.safeInsetTop > 0) {
            cutout.safeInsetTop + gapBelowCutoutPx
        } else {
            statusBarTop + gapBelowCutoutPx
        }

        val anchorCenterX = if (cutoutTopRect != null && !cutoutTopRect.isEmpty) {
            cutoutTopRect.centerX()
        } else {
            bounds.width() / 2
        }

        return PillPlacement(
            anchorCenterX = anchorCenterX,
            topY = topY,
            screenWidth = bounds.width()
        )
    }

    fun getScreenCornerRadii(windowContext: Context): CornerRadiiPx {
        val wm = windowContext.getSystemService(WindowManager::class.java)
        val insets = wm.currentWindowMetrics.windowInsets
        val fallback = 24f * windowContext.resources.displayMetrics.density

        fun radius(position: Int): Float {
            return insets.getRoundedCorner(position)?.radius?.toFloat()?.takeIf { it > 0f } ?: fallback
        }

        return CornerRadiiPx(
            topLeft = radius(RoundedCorner.POSITION_TOP_LEFT),
            topRight = radius(RoundedCorner.POSITION_TOP_RIGHT),
            bottomRight = radius(RoundedCorner.POSITION_BOTTOM_RIGHT),
            bottomLeft = radius(RoundedCorner.POSITION_BOTTOM_LEFT)
        )
    }

    fun isLikelyFullscreen(windowContext: Context): Boolean {
        val wm = windowContext.getSystemService(WindowManager::class.java)
        val insets = wm.currentWindowMetrics.windowInsets
        return !insets.isVisible(WindowInsets.Type.statusBars())
    }
}
