package fr.celestia.freebudsbattery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.content.ContextCompat

object BatteryRingRenderer {
    fun render(context: Context, level: Int, iconRes: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (96f * density).toInt().coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = size / 96f
        canvas.save()
        canvas.scale(scale, scale)

        val valid = level in 0..100
        val color = when {
            !valid -> 0xFFB0B5BA.toInt()
            level < 20 -> 0xFFFF453A.toInt()
            level < 50 -> 0xFFFFC107.toInt()
            else -> 0xFF00C781.toInt()
        }

        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9.5f
            strokeCap = Paint.Cap.ROUND
            color = 0xFF424548.toInt()
        }
        val progress = Paint(track).apply { color = color }
        val arc = RectF(9f, 9f, 87f, 87f)
        canvas.drawArc(arc, 135f, 270f, false, track)
        if (valid && level > 0) {
            canvas.drawArc(arc, 135f, 270f * level / 100f, false, progress)
        }

        val icon = ContextCompat.getDrawable(context, iconRes)
        if (icon != null) {
            val iconBounds = Rect(35, 29, 61, 55)
            icon.setBounds(iconBounds)
            icon.draw(canvas)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 17f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        canvas.drawText(if (valid) "$level%" else "--", 48f, 76f, textPaint)
        canvas.restore()
        return bitmap
    }
}