package fr.celestia.freebudsbattery

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast

class WidgetPinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, BatteryWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        context.getSharedPreferences("widget_diagnostics", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("pin_callback_received", true)
            .putLong("pin_callback_time", System.currentTimeMillis())
            .putString("pin_callback_ids", ids.joinToString(","))
            .apply()

        Toast.makeText(
            context,
            "Confirmation Android reçue. Ouvre FreeBuds Battery pour voir le diagnostic.",
            Toast.LENGTH_LONG
        ).show()
    }
}
