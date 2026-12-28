package fr.celestia.freebudsbattery

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
    private lateinit var batteryStatus: TextView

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
            text = "FreeBuds Battery\n\nLecture directe des batteries des FreeBuds SE 2."
        }
        batteryStatus = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFF202020.toInt())
            text = "Gauche : --    Droite : --    Boîtier : --"
        }
        diagnostic = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF202020.toInt())
        }

        val readBattery = Button(this).apply {
            text = "Lire les 3 niveaux de batterie"
            setOnClickListener { requestBatteryRead() }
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
        layout.addView(batteryStatus, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 18 })
        layout.addView(readBattery, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 12 })
        layout.addView(addWidget, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 12 })
        layout.addView(refresh, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 8 })
        layout.addView(diagnostic, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 24 })

        setContentView(layout)
        showSavedBattery()
        BatteryWidgetProvider.updateAll(this)
        refreshDiagnostic()
    }

    override fun onResume() {
        super.onResume()
        if (::diagnostic.isInitialized) {
            refreshDiagnostic()
            showSavedBattery()
        }
    }

    private fun requestBatteryRead() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH)
            return
        }
        readBatteryInBackground()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BLUETOOTH) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                readBatteryInBackground()
            } else {
                Toast.makeText(this, "L'autorisation Bluetooth est nécessaire pour lire les batteries.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun readBatteryInBackground() {
        batteryStatus.text = "Lecture Bluetooth en cours…"
        Thread {
            try {
                val levels = HuaweiBatteryReader.read(this)
                runOnUiThread {
                    batteryStatus.text = "Gauche : ${levels.left}%    Droite : ${levels.right}%    Boîtier : ${levels.case}%"
                    Toast.makeText(this, "Batteries actualisées.", Toast.LENGTH_SHORT).show()
                    BatteryWidgetProvider.updateAll(this)
                }
            } catch (error: Exception) {
                val message = error.message ?: "Erreur Bluetooth inconnue."
                getSharedPreferences("battery_data", MODE_PRIVATE).edit().putString("last_error", message).apply()
                runOnUiThread {
                    batteryStatus.text = message
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun showSavedBattery() {
        val prefs = getSharedPreferences("battery_data", MODE_PRIVATE)
        val left = prefs.getInt("left", -1)
        val right = prefs.getInt("right", -1)
        val case = prefs.getInt("case", -1)
        batteryStatus.text = if (left >= 0 && right >= 0 && case >= 0) {
            "Gauche : ${left}%    Droite : ${right}%    Boîtier : ${case}%"
        } else {
            prefs.getString("last_error", "Batteries non encore lues.").orEmpty()
        }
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
            "Dernière mise à jour : $lastUpdateText"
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

    companion object {
        private const val REQUEST_BLUETOOTH = 42
    }
}
