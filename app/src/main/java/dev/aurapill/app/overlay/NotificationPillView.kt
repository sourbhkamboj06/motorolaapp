package dev.aurapill.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class NotificationPillView(
    context: Context,
    appIcon: Drawable?,
    labelText: String,
    accentColor: Int,
    private val onTap: () -> Unit,
    private val onSwipeDismiss: () -> Unit
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dismissThresholdPx = 56f * density

    private val iconView: ImageView
    private val textView: TextView

    private var downX = 0f
    private var downY = 0f
    private var isDragging = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val padH = (14 * density).toInt()
        val padV = (8 * density).toInt()
        setPadding(padH, padV, padH, padV)
        elevation = 10f * density

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val bgColor = if (isDark) Color.parseColor("#EE111827") else Color.parseColor("#F4FFFFFF")
        val textColor = if (isDark) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val strokeColor = Color.argb(140, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))

        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f * density
            setColor(bgColor)
            setStroke((1.5f * density).toInt().coerceAtLeast(1), strokeColor)
        }

        val iconSize = (22 * density).toInt()
        iconView = ImageView(context).apply {
            layoutParams = LayoutParams(iconSize, iconSize).apply {
                marginEnd = (8 * density).toInt()
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageDrawable(appIcon)
        }

        textView = TextView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            text = labelText
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = (210 * density).toInt()
        }

        addView(iconView)
        addView(textView)
    }

    fun updateContent(appIcon: Drawable?, labelText: String) {
        iconView.setImageDrawable(appIcon)
        textView.text = labelText
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                }
                if (isDragging) {
                    translationX = dx
                    translationY = dy.coerceAtMost(0f)
                    val progress = (maxOf(abs(dx), abs(dy.coerceAtMost(0f))) / (dismissThresholdPx * 2f))
                        .coerceIn(0f, 0.7f)
                    alpha = 1f - progress
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!isDragging) {
                    onTap()
                } else if (abs(dx) >= dismissThresholdPx || dy <= -dismissThresholdPx) {
                    onSwipeDismiss()
                } else {
                    animate().translationX(0f).translationY(0f).alpha(1f).setDuration(150L).start()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                animate().translationX(0f).translationY(0f).alpha(1f).setDuration(150L).start()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
