package fr.celestia.freebudsbattery

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class WidgetConfigActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var sizeDp = 80
    private var darkBackground = false
    private lateinit var compactButton: Button
    private lateinit var largeButton: Button
    private lateinit var transparentButton: Button
    private lateinit var darkButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefs = getSharedPreferences("widget_settings_$widgetId", MODE_PRIVATE)
        sizeDp = prefs.getInt("size_dp", 80)
        darkBackground = prefs.getBoolean("dark_background", false)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(22))
            setBackgroundColor(Color.rgb(13, 17, 26))
        }
        root.addView(TextView(this).apply {
            text = "Personnaliser le widget"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Choisis l’apparence de cette instance du widget."
            textSize = 14f
            setTextColor(Color.LTGRAY)
        }, params(top = 8))

        root.addView(section("TAILLE"), params(top = 20))
        compactButton = optionButton("Compacte") { sizeDp = 80; refreshOptions() }
        largeButton = optionButton("Agrandie") { sizeDp = 100; refreshOptions() }
        root.addView(compactButton, params(top = 8))
        root.addView(largeButton, params(top = 8))

        root.addView(section("ARRIÈRE-PLAN"), params(top = 20))
        transparentButton = optionButton("Transparent") { darkBackground = false; refreshOptions() }
        darkButton = optionButton("Sombre") { darkBackground = true; refreshOptions() }
        root.addView(transparentButton, params(top = 8))
        root.addView(darkButton, params(top = 8))

        root.addView(TextView(this).apply {
            text = "Par défaut : compact, transparent, trois batteries côte à côte et couleurs automatiques."
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }, params(top = 18))

        root.addView(Button(this).apply {
            text = "Enregistrer"
            isAllCaps = false
            setOnClickListener {
                prefs.edit().putInt("size_dp", sizeDp)
                    .putBoolean("dark_background", darkBackground).apply()
                BatteryWidgetProvider.updateWidget(
                    this@WidgetConfigActivity,
                    AppWidgetManager.getInstance(this@WidgetConfigActivity),
                    widgetId
                )
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                finish()
            }
        }, params(top = 22))
        setContentView(root)
        refreshOptions()
    }

    private fun refreshOptions() {
        compactButton.background = rounded(if (sizeDp == 80) SELECTED else NORMAL)
        largeButton.background = rounded(if (sizeDp == 100) SELECTED else NORMAL)
        transparentButton.background = rounded(if (!darkBackground) SELECTED else NORMAL)
        darkButton.background = rounded(if (darkBackground) SELECTED else NORMAL)
    }

    private fun optionButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setOnClickListener { action() }
        }

    private fun section(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        setTextColor(Color.LTGRAY)
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun rounded(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(14).toFloat()
    }

    private fun params(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private val SELECTED = Color.rgb(0, 130, 190)
        private val NORMAL = Color.rgb(43, 52, 68)
    }
}
