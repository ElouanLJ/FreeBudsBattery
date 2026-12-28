package fr.celestia.freebudsbattery

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class BluetoothConnectionReceiver : BroadcastReceiver() {
    @Suppress("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        val device = if (android.os.Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        if (device?.name?.equals("HUAWEI FreeBuds SE 2", ignoreCase = true) != true) return

        val request = OneTimeWorkRequestBuilder<BatteryRefreshWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            BatteryWidgetProvider.CONNECT_REFRESH_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}