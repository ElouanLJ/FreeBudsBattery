package fr.celestia.freebudsbattery

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var diagnostic: TextView
    private lateinit var batteryStatus: TextView
    private lateinit var leftPreview: ImageView
    private lateinit var rightPreview: ImageView
    private lateinit var casePreview: ImageView
    private lateinit var connectionStatus: TextView

    private val pageColor = Color.rgb(13, 17, 26)
    private val cardColor = Color.rgb(25, 31, 43)
    private val mutedColor = Color.rgb(157, 168, 185)
    private val accentColor = Color.rgb(0, 205, 235)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        showSavedBattery()
        BatteryWidgetProvider.updateAll(this)
        refreshDiagnostic()
        requestBluetoothPermissionOnLaunch()
    }

    override fun onResume() {
        super.onResume()
        if (::diagnostic.isInitialized) {
            refreshDiagnostic()
            showSavedBattery()
        }
    }

    private fun buildInterface() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(pageColor)
            isFillViewport = true
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
        }
        scroll.addView(root)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_image)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(54), dp(54)))
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        heading.addView(text("FreeBuds Battery", 23f, Color.WHITE, true))
        heading.addView(text("Huawei FreeBuds SE 2", 13f, mutedColor).apply {
            setPadding(0, dp(3), 0, 0)
        })
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header)

        val statusCard = panel().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(20, 42, 51), 18)
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        val statusDot = text("●", 13f, accentColor, true)
        statusCard.addView(statusDot, LinearLayout.LayoutParams(dp(22), -2))
        connectionStatus = text("En attente des écouteurs", 13f, Color.rgb(220, 244, 248), true)
        statusCard.addView(connectionStatus)
        root.addView(statusCard, marginParams(top = 24))

        root.addView(text("BATTERIES", 11f, mutedColor, true).apply {
            letterSpacing = 0.12f
            setPadding(dp(2), dp(28), 0, dp(12))
        })
        val batteryCard = panel().apply {
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(21, 27, 38), 26)
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        leftPreview = batteryPreview(R.drawable.ic_earbud_left, "Écouteur gauche")
        rightPreview = batteryPreview(R.drawable.ic_earbud_right, "Écouteur droit")
        casePreview = batteryPreview(R.drawable.ic_charging_case, "Boîtier de charge")
        listOf(leftPreview, rightPreview, casePreview).forEach { preview ->
            batteryCard.addView(preview, LinearLayout.LayoutParams(0, dp(96), 1f))
        }
        root.addView(batteryCard)

        batteryStatus = text("Les niveaux s’afficheront ici dès la première lecture.", 12f, mutedColor)
        batteryStatus.gravity = Gravity.CENTER
        root.addView(batteryStatus, marginParams(top = 12))

        val readButton = Button(this).apply {
            text = "Actualiser les batteries"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(5, 23, 30))
            background = rounded(accentColor, 18)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { requestBatteryRead() }
        }
        root.addView(readButton, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(22) })

        val widgetButton = Button(this).apply {
            text = "Ajouter le widget"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(43, 53, 68), 18)
            setOnClickListener { requestWidgetPin() }
        }
        root.addView(widgetButton, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) })

        root.addView(text("ACTUALISATION AUTOMATIQUE", 11f, mutedColor, true).apply {
            letterSpacing = 0.10f
            setPadding(dp(2), dp(28), 0, dp(10))
        })
        root.addView(panel().apply {
            background = rounded(Color.rgb(21, 27, 38), 20)
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(15), dp(15), dp(15))
            addView(text("↻", 25f, accentColor, true), LinearLayout.LayoutParams(dp(34), -2))
            addView(text("Les batteries sont actualisées périodiquement et lors de la reconnexion Bluetooth. Android peut décaler certaines lectures pour économiser la batterie.", 12f, mutedColor))
        })

        // Keep diagnostic state available internally without exposing technical details in the main screen.
        diagnostic = text("", 10f, mutedColor)
        setContentView(scroll)
    }

    private fun batteryPreview(iconRes: Int, description: String) = ImageView(this).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = description
        setImageBitmap(BatteryRingRenderer.render(this@MainActivity, -1, iconRes))
    }

    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(cardColor, 22)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun marginParams(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = dp(top)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun requestBluetoothPermissionOnLaunch() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            connectionStatus.text = "Autorisation Bluetooth requise"
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH)
        } else {
            readBatteryInBackground()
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
        connectionStatus.text = "●  Connexion Bluetooth en cours"
        Thread {
            try {
                val levels = HuaweiBatteryReader.read(this)
                runOnUiThread {
                    updateValues(levels.left, levels.right, levels.case)
                    batteryStatus.text = "Dernière lecture : à l’instant"
                    connectionStatus.text = "●  Batteries actualisées"
                    Toast.makeText(this, "Batteries actualisées.", Toast.LENGTH_SHORT).show()
                    BatteryWidgetProvider.updateAll(this)
                }
            } catch (error: Exception) {
                val message = error.message ?: "Erreur Bluetooth inconnue."
                getSharedPreferences("battery_data", MODE_PRIVATE).edit().putString("last_error", message).apply()
                runOnUiThread {
                    batteryStatus.text = message
                    connectionStatus.text = "●  Écouteurs indisponibles"
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun updateValues(left: Int, right: Int, case: Int) {
        leftPreview.setImageBitmap(BatteryRingRenderer.render(this, left, R.drawable.ic_earbud_left))
        rightPreview.setImageBitmap(BatteryRingRenderer.render(this, right, R.drawable.ic_earbud_right))
        casePreview.setImageBitmap(BatteryRingRenderer.render(this, case, R.drawable.ic_charging_case))
    }

    private fun showSavedBattery() {
        val prefs = getSharedPreferences("battery_data", MODE_PRIVATE)
        val left = prefs.getInt("left", -1)
        val right = prefs.getInt("right", -1)
        val case = prefs.getInt("case", -1)
        updateValues(left, right, case)
        if (left in 0..100 && right in 0..100 && case in 0..100) {
            batteryStatus.text = "Dernière lecture enregistrée"
            connectionStatus.text = "●  Données disponibles"
        } else {
            batteryStatus.text = prefs.getString("last_error", "Les batteries n’ont pas encore été lues.").orEmpty()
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
        val requestTimeText = if (requestTime == 0L) "jamais" else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(requestTime))
        val lastBroadcast = prefs.getString("last_widget_broadcast", "aucun").orEmpty()
        val lastBroadcastIds = prefs.getString("last_widget_broadcast_ids", "").orEmpty()
        val providerEnabled = prefs.getBoolean("provider_enabled", false)
        val updates = prefs.getInt("on_update_count", 0)
        val lastUpdate = prefs.getLong("last_update", 0L)
        val lastUpdateText = if (lastUpdate == 0L) "jamais" else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastUpdate))
        diagnostic.text = "Widgets enregistrés : ${ids.size}\nIdentifiants : ${ids.joinToString(",").ifBlank { "aucun" }}\nÉpinglage pris en charge : $supported\nDernier résultat : $requestResult\nDernière demande : $requestTimeText\nConfirmation reçue : ${if (callback) "oui" else "non"}\nIDs confirmation : ${callbackIds.ifBlank { "aucun" }}\nProvider activé : ${if (providerEnabled) "oui" else "non"}\nDernier broadcast : $lastBroadcast\nIDs broadcast : ${lastBroadcastIds.ifBlank { "aucun" }}\nAppels de mise à jour : $updates\nDernière mise à jour : $lastUpdateText"
    }

    private fun requestWidgetPin() {
        val manager = AppWidgetManager.getInstance(this)
        val prefs = getSharedPreferences("widget_diagnostics", MODE_PRIVATE)
        val supported = manager.isRequestPinAppWidgetSupported
        prefs.edit().putString("pin_supported", if (supported) "oui" else "non")
            .putLong("pin_request_time", System.currentTimeMillis())
            .putString("pin_request_result", "en cours").apply()
        if (!supported) {
            prefs.edit().putString("pin_request_result", "non pris en charge").apply()
            refreshDiagnostic()
            Toast.makeText(this, "L'ajout direct n'est pas pris en charge par ce lanceur.", Toast.LENGTH_LONG).show()
            return
        }
        val provider = ComponentName(this, BatteryWidgetProvider::class.java)
        val callbackIntent = Intent(this, WidgetPinReceiver::class.java).setAction("fr.celestia.freebudsbattery.WIDGET_PINNED")
        val callback = PendingIntent.getBroadcast(this, 1001, callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val requested = manager.requestPinAppWidget(provider, null, callback)
        prefs.edit().putString("pin_request_result", if (requested) "demande acceptée par Android" else "demande refusée par Android").apply()
        refreshDiagnostic()
        if (!requested) Toast.makeText(this, "Samsung n'a pas accepté la demande d'ajout du widget.", Toast.LENGTH_LONG).show()
    }

    companion object { private const val REQUEST_BLUETOOTH = 42 }
}
