package fr.celestia.freebudsbattery

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val status = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFF202020.toInt())
            setPadding(32, 48, 32, 32)
            text = "FreeBuds Battery\n\nPrototype du widget compact.\n\nLes niveaux gauche, droit et boîtier restent affichés « -- » tant qu'Android ne fournit pas de données individuelles fiables. Ouvre cette application pour actualiser le widget."
        }
        setContentView(status)
        BatteryWidgetProvider.updateAll(this)
    }
}
