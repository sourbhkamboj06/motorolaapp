package dev.aurapill.app.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator
import dev.aurapill.app.core.CornerRadiiPx

class EdgeLightingView(
    context: Context,
    private val cornerRadii: CornerRadiiPx,
    private val glowColor: Int,
    thicknessDp: Int,
    speedMultiplier: Float
) : View(context) {

    private val density = resources.displayMetrics.density
    private val strokePx = thicknessDp * density

    private val borderPath = Path()
    private val borderRect = RectF()
    private val shaderMatrix = Matrix()
    private var sweepGradient: SweepGradient? = null
    private var rotationAngle = 0f

    private val outerHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx * 2.4f
        alpha = 95
    }

    private val innerCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        alpha = 245
    }

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = (2400f / speedMultiplier.coerceIn(0.5f, 3.0f)).toLong()
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { anim ->
            rotationAngle = anim.animatedValue as Float
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val inset = strokePx * 0.55f
        borderRect.set(inset, inset, w - inset, h - inset)

        val radii = floatArrayOf(
            (cornerRadii.topLeft - inset).coerceAtLeast(0f),
            (cornerRadii.topLeft - inset).coerceAtLeast(0f),
            (cornerRadii.topRight - inset).coerceAtLeast(0f),
            (cornerRadii.topRight - inset).coerceAtLeast(0f),
            (cornerRadii.bottomRight - inset).coerceAtLeast(0f),
            (cornerRadii.bottomRight - inset).coerceAtLeast(0f),
            (cornerRadii.bottomLeft - inset).coerceAtLeast(0f),
            (cornerRadii.bottomLeft - inset).coerceAtLeast(0f)
        )
        borderPath.reset()
        borderPath.addRoundRect(borderRect, radii, Path.Direction.CW)

        val transparentColor = Color.argb(0, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))
        val softColor = Color.argb(140, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))

        sweepGradient = SweepGradient(
            w / 2f,
            h / 2f,
            intArrayOf(
                glowColor,
                softColor,
                transparentColor,
                softColor,
                glowColor,
                softColor,
                transparentColor,
                glowColor
            ),
            null
        )
        outerHaloPaint.shader = sweepGradient
        innerCorePaint.shader = sweepGradient
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isStarted) {
            animator.start()
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val gradient = sweepGradient ?: return
        shaderMatrix.setRotate(rotationAngle, width / 2f, height / 2f)
        gradient.setLocalMatrix(shaderMatrix)
        canvas.drawPath(borderPath, outerHaloPaint)
        canvas.drawPath(borderPath, innerCorePaint)
    }
}
