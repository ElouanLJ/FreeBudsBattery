package fr.celestia.freebudsbattery

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.io.IOException

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS) ?: intArrayOf()
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit()
            .putString("last_widget_broadcast", intent.action ?: "action inconnue")
            .putString("last_widget_broadcast_ids", ids.joinToString(","))
            .putLong("last_widget_broadcast_time", System.currentTimeMillis())
            .apply()

        if (intent.action == ACTION_REFRESH) {
            val pending = goAsync()
            Thread {
                try {
                    HuaweiBatteryReader.read(context)
                } catch (error: Exception) {
                    context.getSharedPreferences("battery_data", Context.MODE_PRIVATE)
                        .edit().putString("last_error", error.message ?: "Erreur Bluetooth").apply()
                } finally {
                    updateAll(context)
                    pending.finish()
                }
            }.start()
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("on_update_count", prefs.getInt("on_update_count", 0) + 1)
            .putLong("last_update", System.currentTimeMillis())
            .putString("last_ids", ids.joinToString(","))
            .apply()
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onEnabled(context: Context) {
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit().putBoolean("provider_enabled", true).apply()
    }

    override fun onDisabled(context: Context) {
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit().putBoolean("provider_enabled", false).putString("last_ids", "").apply()
    }

    companion object {
        const val ACTION_REFRESH = "fr.celestia.freebudsbattery.REFRESH_BATTERY"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, BatteryWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateWidget(context, manager, it) }
        }

        private fun circleForLevel(level: Int): Int = when {
            level !in 0..100 -> R.drawable.battery_circle_unknown
            level < 20 -> R.drawable.battery_circle_low
            level < 50 -> R.drawable.battery_circle_medium
            else -> R.drawable.battery_circle_high
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("battery_data", Context.MODE_PRIVATE)
            val left = prefs.getInt("left", -1)
            val right = prefs.getInt("right", -1)
            val case = prefs.getInt("case", -1)
            val views = RemoteViews(context.packageName, R.layout.battery_widget).apply {
                setTextViewText(R.id.left_battery, if (left in 0..100) "$left%" else "--")
                setTextViewText(R.id.right_battery, if (right in 0..100) "$right%" else "--")
                setTextViewText(R.id.case_battery, if (case in 0..100) "$case%" else "--")
                setInt(R.id.left_circle, "setBackgroundResource", circleForLevel(left))
                setInt(R.id.right_circle, "setBackgroundResource", circleForLevel(right))
                setInt(R.id.case_circle, "setBackgroundResource", circleForLevel(case))
                val refreshIntent = Intent(context, BatteryWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH
                }
                val pending = PendingIntent.getBroadcast(
                    context, id, refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }
}
