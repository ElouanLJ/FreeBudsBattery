package fr.celestia.freebudsbattery

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == BluetoothDevice.ACTION_BATTERY_LEVEL_CHANGED) {
                val level = intent.getIntExtra(BluetoothDevice.EXTRA_BATTERY_LEVEL, -1)
                if (level in 0..100) {
                    status.text = "Niveau Bluetooth générique détecté : $level%\n\nAndroid ne permet pas toujours de savoir s'il s'agit de l'écouteur gauche, droit ou du boîtier. Le widget conserve donc « -- » pour les valeurs individuelles non identifiées."
                }
                BatteryWidgetProvider.updateAll(context)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFF202020.toInt())
            setPadding(32, 48, 32, 32)
            text = "FreeBuds Battery\n\nPrototype du widget compact. Les niveaux individuels ne seront affichés que lorsqu'Android les fournit de manière identifiable."
        }
        setContentView(status)
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 100)
        }
        val filter = IntentFilter(BluetoothDevice.ACTION_BATTERY_LEVEL_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(receiver) } catch (_: IllegalArgumentException) { }
        super.onDestroy()
    }
}
