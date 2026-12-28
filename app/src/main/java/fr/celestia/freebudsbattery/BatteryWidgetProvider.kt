package fr.celestia.freebudsbattery

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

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
        scheduleAutomaticRefresh(context)
        val prefs = context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("on_update_count", prefs.getInt("on_update_count", 0) + 1)
            .putLong("last_update", System.currentTimeMillis())
            .putString("last_ids", ids.joinToString(","))
            .apply()
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onEnabled(context: Context) {
        scheduleAutomaticRefresh(context)
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit().putBoolean("provider_enabled", true).apply()
    }

    override fun onDisabled(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(AUTO_REFRESH_WORK)
        WorkManager.getInstance(context).cancelUniqueWork(CONNECT_REFRESH_WORK)
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit().putBoolean("provider_enabled", false).putString("last_ids", "").apply()
    }

    companion object {
        const val ACTION_REFRESH = "fr.celestia.freebudsbattery.REFRESH_BATTERY"
        const val AUTO_REFRESH_WORK = "freebuds_periodic_battery_refresh"
        const val CONNECT_REFRESH_WORK = "freebuds_connect_battery_refresh"

        fun scheduleAutomaticRefresh(context: Context) {
            val request = PeriodicWorkRequestBuilder<BatteryRefreshWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                AUTO_REFRESH_WORK, ExistingPeriodicWorkPolicy.KEEP, request
            )
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, BatteryWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("battery_data", Context.MODE_PRIVATE)
            val left = prefs.getInt("left", -1)
            val right = prefs.getInt("right", -1)
            val case = prefs.getInt("case", -1)
            val settings = context.getSharedPreferences("widget_settings_$id", Context.MODE_PRIVATE)
            val sizeDp = settings.getInt("size_dp", 80)
            val darkBackground = settings.getBoolean("dark_background", false)
            val views = RemoteViews(context.packageName, R.layout.battery_widget).apply {
                setImageViewBitmap(R.id.left_ring, BatteryRingRenderer.render(context, left, R.drawable.ic_earbud_left, sizeDp))
                setImageViewBitmap(R.id.right_ring, BatteryRingRenderer.render(context, right, R.drawable.ic_earbud_right, sizeDp))
                setImageViewBitmap(R.id.case_ring, BatteryRingRenderer.render(context, case, R.drawable.ic_charging_case, sizeDp))
                setViewLayoutHeight(R.id.left_ring, sizeDp.toFloat(), android.util.TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.right_ring, sizeDp.toFloat(), android.util.TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.case_ring, sizeDp.toFloat(), android.util.TypedValue.COMPLEX_UNIT_DIP)
                setInt(R.id.widget_root, "setBackgroundColor",
                    if (darkBackground) Color.argb(210, 12, 16, 25) else Color.TRANSPARENT)
                val refreshIntent = Intent(context, BatteryWidgetProvider::class.java).apply { action = ACTION_REFRESH }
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
