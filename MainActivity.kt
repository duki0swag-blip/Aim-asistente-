package com.venice.crosshair

import android.Manifest
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val proj = 10
    private val notif = 11

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }
        box.addView(TextView(this).apply {
            text = "1. Permite dibujar sobre otras apps\n2. Activa el servicio de accesibilidad\n3. Inicia y acepta la captura"
            textSize = 16f
        })
        box.addView(Button(this).apply {
            text = "Permiso de overlay"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })
        box.addView(Button(this).apply {
            text = "Accesibilidad"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        box.addView(Button(this).apply {
            text = "Iniciar crosshair"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) return@setOnClickListener
                startForegroundService(Intent(this@MainActivity, OverlayService::class.java)
                    .setAction(OverlayService.A_START))
                askProjection()
            }
        })
        box.addView(Button(this).apply {
            text = "Detener"
            setOnClickListener {
                startService(Intent(this@MainActivity, OverlayService::class.java)
                    .setAction(OverlayService.A_STOP))
            }
        })
        box.addView(Button(this).apply {
            text = "Ajustes"
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        })
        setContentView(box)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), notif)
    }

    private fun askProjection() {
        val m = getSystemService(MediaProjectionManager::class.java)
        startActivityForResult(m.createScreenCaptureIntent(), proj)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == proj && res == RESULT_OK && data != null) {
            startService(Intent(this, OverlayService::class.java)
                .setAction(OverlayService.A_PROJ)
                .putExtra("code", res)
                .putExtra("data", data))
        }
    }
}
