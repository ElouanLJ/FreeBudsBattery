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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var diagnostic: TextView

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
        diagnostic = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF202020.toInt())
        }

        val addWidget = Button(this).apply {
            text = "Ajouter le widget à l'écran d'accueil"
            setOnClickListener { requestWidgetPin() }
        }
        val refresh = Button(this).apply {
            text = "Actualiser le diagnostic"
            setOnClickListener { refreshDiagnostic() }
        }

        layout.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        layout.addView(addWidget, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 24 })
        layout.addView(refresh, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 8 })
        layout.addView(diagnostic, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 24 })

        setContentView(layout)
        BatteryWidgetProvider.updateAll(this)
        refreshDiagnostic()
    }

    override fun onResume() {
        super.onResume()
        if (::diagnostic.isInitialized) refreshDiagnostic()
    }

    private fun refreshDiagnostic() {
        val manager = AppWidgetManager.getInstance(this)
        val component = ComponentName(this, BatteryWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        val prefs = getSharedPreferences("widget_diagnostics", MODE_PRIVATE)
        val callback = prefs.getBoolean("pin_callback_received", false)
        val callbackIds = prefs.getString("pin_callback_ids", "").orEmpty()
        val supported = prefs.getString("pin_supported", "inconnu")
        val requestResult = prefs.getString("pin_request_result", "aucune demande")
        val requestTime = prefs.getLong("pin_request_time", 0L)
        val requestTimeText = if (requestTime == 0L) "jamais" else
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(requestTime))
        val lastBroadcast = prefs.getString("last_widget_broadcast", "aucun").orEmpty()
        val lastBroadcastIds = prefs.getString("last_widget_broadcast_ids", "").orEmpty()
        val providerEnabled = prefs.getBoolean("provider_enabled", false)
        val updates = prefs.getInt("on_update_count", 0)
        val lastUpdate = prefs.getLong("last_update", 0L)
        val lastUpdateText = if (lastUpdate == 0L) "jamais" else
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastUpdate))

        diagnostic.text = "DIAGNOSTIC DU WIDGET\n\n" +
            "Widgets enregistrés par Android : ${ids.size}\n" +
            "Identifiants actuels : ${ids.joinToString(",").ifBlank { "aucun" }}\n" +
            "Épinglage pris en charge : $supported\n" +
            "Dernier résultat de demande : $requestResult\n" +
            "Dernière demande : $requestTimeText\n" +
            "Confirmation d'ajout reçue : ${if (callback) "oui" else "non"}\n" +
            "Identifiants à la confirmation : ${callbackIds.ifBlank { "aucun" }}\n" +
            "Provider activé : ${if (providerEnabled) "oui" else "non"}\n" +
            "Dernier broadcast widget : $lastBroadcast\n" +
            "IDs du broadcast : ${lastBroadcastIds.ifBlank { "aucun" }}\n" +
            "Appels de mise à jour reçus : $updates\n" +
            "Dernière mise à jour : $lastUpdateText\n\n" +
            "Après avoir tenté d'ajouter le widget et constaté sa disparition, reviens ici et appuie sur « Actualiser le diagnostic »."
    }

    private fun requestWidgetPin() {
        val manager = AppWidgetManager.getInstance(this)
        val prefs = getSharedPreferences("widget_diagnostics", MODE_PRIVATE)
        val supported = manager.isRequestPinAppWidgetSupported
        prefs.edit()
            .putString("pin_supported", if (supported) "oui" else "non")
            .putLong("pin_request_time", System.currentTimeMillis())
            .putString("pin_request_result", "en cours")
            .apply()

        if (!supported) {
            prefs.edit().putString("pin_request_result", "non pris en charge").apply()
            refreshDiagnostic()
            Toast.makeText(this, "L'ajout direct n'est pas pris en charge par ce lanceur.", Toast.LENGTH_LONG).show()
            return
        }

        val provider = ComponentName(this, BatteryWidgetProvider::class.java)
        val callbackIntent = Intent(this, WidgetPinReceiver::class.java)
            .setAction("fr.celestia.freebudsbattery.WIDGET_PINNED")
        val callback = PendingIntent.getBroadcast(
            this, 1001, callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val requested = manager.requestPinAppWidget(provider, null, callback)
        prefs.edit()
            .putString("pin_request_result", if (requested) "demande acceptée par Android" else "demande refusée par Android")
            .apply()
        refreshDiagnostic()
        if (!requested) {
            Toast.makeText(this, "Samsung n'a pas accepté la demande d'ajout du widget.", Toast.LENGTH_LONG).show()
        }
    }
}
