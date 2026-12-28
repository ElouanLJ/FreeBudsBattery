package fr.celestia.freebudsbattery

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class BatteryRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            HuaweiBatteryReader.read(applicationContext)
            BatteryWidgetProvider.updateAll(applicationContext)
            Result.success()
        } catch (error: SecurityException) {
            applicationContext.getSharedPreferences("battery_data", Context.MODE_PRIVATE)
                .edit().putString("last_error", "Autorisation Bluetooth manquante. Ouvre l'application et autorise Bluetooth.").apply()
            BatteryWidgetProvider.updateAll(applicationContext)
            Result.failure()
        } catch (error: Exception) {
            applicationContext.getSharedPreferences("battery_data", Context.MODE_PRIVATE)
                .edit().putString("last_error", error.message ?: "Lecture Bluetooth impossible").apply()
            BatteryWidgetProvider.updateAll(applicationContext)
            Result.retry()
        }
    }
}