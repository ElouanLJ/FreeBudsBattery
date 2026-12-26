package fr.celestia.freebudsbattery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class WidgetPinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Toast.makeText(
            context,
            "Demande d'ajout du widget confirmée par Android.",
            Toast.LENGTH_LONG
        ).show()
    }
}