package fr.celestia.freebudsbattery

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: android.content.Intent) {
        val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS) ?: intArrayOf()
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit()
            .putString("last_widget_broadcast", intent.action ?: "action inconnue")
            .putString("last_widget_broadcast_ids", ids.joinToString(","))
            .putLong("last_widget_broadcast_time", System.currentTimeMillis())
            .apply()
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
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, BatteryWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.battery_widget).apply {
                setTextViewText(R.id.left_battery, "--")
                setTextViewText(R.id.right_battery, "--")
                setTextViewText(R.id.case_battery, "--")
            }
            manager.updateAppWidget(id, views)
        }
    }
}
