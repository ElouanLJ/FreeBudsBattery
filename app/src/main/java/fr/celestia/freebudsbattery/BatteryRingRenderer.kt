package fr.celestia.freebudsbattery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF

object BatteryRingRenderer {
    fun render(context: Context, level: Int, iconRes: Int, sizeDp: Int = 80): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (sizeDp * density).toInt().coerceAtLeast(80)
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

        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
            color = 0xFF424548.toInt()
        }
        val progress = Paint(track).apply { color = arcColor }
        val arc = RectF(7f, 7f, 73f, 73f)
        canvas.drawArc(arc, 135f, 270f, false, track)
        if (valid && level > 0) {
            canvas.drawArc(arc, 135f, 270f * level / 100f, false, progress)
        }

        val icon = context.getDrawable(iconRes)
        if (icon != null) {
            // Larger device pictogram, visually balanced inside the ring.
            icon.setBounds(Rect(27, 21, 53, 47))
            icon.draw(canvas)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 17f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        canvas.drawText(if (valid) "$level" else "--", 40f, 74f, textPaint)
        canvas.restore()
        return bitmap
    }
}
