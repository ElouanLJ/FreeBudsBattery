package fr.celestia.freebudsbattery

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 48, 32, 32)
        }

        val status = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFF202020.toInt())
            text = "FreeBuds Battery\n\nWidget compact pour FreeBuds SE 2.\n\nLes niveaux gauche, droit et boîtier restent affichés « -- » tant qu'Android ne fournit pas de données individuelles fiables."
        }

        val addWidget = Button(this).apply {
            text = "Ajouter le widget à l'écran d'accueil"
            setOnClickListener { requestWidgetPin() }
        }

        layout.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        layout.addView(addWidget, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 32
        })

        setContentView(layout)
        BatteryWidgetProvider.updateAll(this)
    }

    private fun requestWidgetPin() {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            Toast.makeText(
                this,
                "L'ajout direct n'est pas pris en charge par ce lanceur.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val provider = ComponentName(this, BatteryWidgetProvider::class.java)
        val callbackIntent = Intent(this, WidgetPinReceiver::class.java)
            .setAction("fr.celestia.freebudsbattery.WIDGET_PINNED")
        val callback = PendingIntent.getBroadcast(
            this,
            1001,
            callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val requested = manager.requestPinAppWidget(provider, null, callback)
        if (!requested) {
            Toast.makeText(
                this,
                "Samsung n'a pas accepté la demande d'ajout du widget.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
