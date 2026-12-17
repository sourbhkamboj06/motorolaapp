package dev.aurapill.app.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable

object AppColorExtractor {

    private const val SAMPLE_SIZE = 24
    private const val DEFAULT_COLOR = 0xFF38BDF8.toInt()

    fun extractAccentColor(drawable: Drawable?, fallbackColor: Int = DEFAULT_COLOR): Int {
        if (drawable == null) return fallbackColor

        val bitmap = Bitmap.createBitmap(SAMPLE_SIZE, SAMPLE_SIZE, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
            drawable.draw(canvas)

            val hsv = FloatArray(3)
            val hueBuckets = IntArray(36)
            val bucketR = LongArray(36)
            val bucketG = LongArray(36)
            val bucketB = LongArray(36)

            for (y in 0 until SAMPLE_SIZE) {
                for (x in 0 until SAMPLE_SIZE) {
                    val pixel = bitmap.getPixel(x, y)
                    if (Color.alpha(pixel) < 160) continue

                    Color.colorToHSV(pixel, hsv)
                    val saturation = hsv[1]
                    val value = hsv[2]

                    if (saturation < 0.25f || value < 0.2f || (value > 0.96f && saturation < 0.35f)) {
                        continue
                    }

                    val bucket = ((hsv[0] / 10f).toInt()).coerceIn(0, 35)
                    val weight = ((saturation * 3f) + value).toInt().coerceAtLeast(1)
                    hueBuckets[bucket] += weight
                    bucketR[bucket] += Color.red(pixel) * weight
                    bucketG[bucket] += Color.green(pixel) * weight
                    bucketB[bucket] += Color.blue(pixel) * weight
                }
            }

            var bestBucket = -1
            var bestWeight = 0
            for (i in hueBuckets.indices) {
                if (hueBuckets[i] > bestWeight) {
                    bestWeight = hueBuckets[i]
                    bestBucket = i
                }
            }

            if (bestBucket == -1 || bestWeight == 0) return fallbackColor

            val r = (bucketR[bestBucket] / bestWeight).toInt().coerceIn(0, 255)
            val g = (bucketG[bestBucket] / bestWeight).toInt().coerceIn(0, 255)
            val b = (bucketB[bestBucket] / bestWeight).toInt().coerceIn(0, 255)

            Color.RGBToHSV(r, g, b, hsv)
            hsv[1] = hsv[1].coerceAtLeast(0.65f)
            hsv[2] = hsv[2].coerceAtLeast(0.85f)
            return Color.HSVToColor(255, hsv)
        } finally {
            bitmap.recycle()
        }
    }
}
