package fr.celestia.freebudsbattery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF

object BatteryRingRenderer {
    fun render(context: Context, level: Int, iconRes: Int, sizeDp: Int = 58): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = size / 80f
        canvas.save()
        canvas.scale(scale, scale)

        val valid = level in 0..100
        val arcColor = when {
            !valid -> 0xFFB0B5BA.toInt()
            level < 20 -> 0xFFFF453A.toInt()
            level < 50 -> 0xFFFFC107.toInt()
            else -> 0xFF00C781.toInt()
        }

        // Thick, open-bottom battery gauge matching the supplied reference.
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9.5f
            strokeCap = Paint.Cap.ROUND
            color = 0xFF414244.toInt()
        }
        val progress = Paint(track).apply { color = arcColor }
        val arc = RectF(5.5f, 5.5f, 74.5f, 74.5f)
        canvas.drawArc(arc, 135f, 270f, false, track)
        if (valid && level > 0) {
            canvas.drawArc(arc, 135f, 270f * level / 100f, false, progress)
        }

        // Device pictogram sits in the middle of the open ring, slightly below center.
        context.getDrawable(iconRes)?.let { icon ->
            icon.setBounds(Rect(29, 30, 51, 56))
            icon.draw(canvas)
        }

        // Battery value sits beneath the pictogram, in the opening of the gauge.
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 17f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        canvas.drawText(if (valid) "$level" else "--", 40f, 78f, textPaint)
        canvas.restore()
        return bitmap
    }
}
