package com.venice.crosshair

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        box.addView(Switch(this).apply {
            text = "Mostrar crosshair"
            isChecked = Prefs.crosshair(this@SettingsActivity)
            setOnCheckedChangeListener { _, v ->
                Prefs.setCrosshair(this@SettingsActivity, v)
                startService(Intent(this@SettingsActivity, OverlayService::class.java)
                    .setAction(OverlayService.A_REFRESH))
            }
        })

        box.addView(TextView(this).apply {
            text = "Ayuda de apuntado"
            textSize = 18f
            setPadding(0, 48, 0, 0)
        })

        box.addView(Switch(this).apply {
            text = "Activar (imán a la cabeza)"
            isChecked = Prefs.aim(this@SettingsActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setAim(this@SettingsActivity, v) }
        })

        box.addView(TextView(this).apply { text = "Fuerza de corrección"; setPadding(0, 32, 0, 0) })
        box.addView(SeekBar(this).apply {
            max = 100
            progress = (Prefs.gain(this@SettingsActivity) * 100).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) Prefs.setGain(this@SettingsActivity, p / 100f)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        setContentView(box)
    }
}
