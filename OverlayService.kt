package com.venice.crosshair

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.venice.crosshair.inject.A11yInjector
import com.venice.crosshair.inject.RootInjector
import com.venice.crosshair.inject.TouchInjector

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var cross: CrosshairView? = null
    private var panel: View? = null
    private var engine: AimEngine? = null
    private var projection: MediaProjection? = null

    private val cb = object : MediaProjection.Callback() {
        override fun onStop() { engine?.stop(); engine = null }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        startForeground(NID, notification())
    }

    override fun onStartCommand(i: Intent?, f: Int, startId: Int): Int {
        when (i?.action) {
            A_START -> { showPanel(); refreshCrosshair() }
            A_REFRESH -> refreshCrosshair()
            A_PROJ -> startEngine(i)
            A_STOP -> stopSelf()
        }
        return START_STICKY
    }

    private fun refreshCrosshair() {
        cross?.let { runCatching { wm.removeView(it) } }
        cross = null
        if (!Prefs.crosshair(this)) return
        val v = CrosshairView(this)
        val lp = WindowManager.LayoutParams(
            90, 90,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        wm.addView(v, lp)
        cross = v
    }

    private fun showPanel() {
        if (panel != null) return
        val v = TextView(this).apply {
            text = "◎"
            textSize = 20f
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_panel)
            setOnClickListener {
                startActivity(Intent(this@OverlayService, SettingsActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        val lp = WindowManager.LayoutParams(
            110, 110,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 300 }

        var dx = 0; var dy = 0
        var x0 = 0; var y0 = 0
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    dx = lp.x; dy = lp.y; x0 = e.rawX.toInt(); y0 = e.rawY.toInt(); true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = dx + (e.rawX.toInt() - x0)
                    lp.y = dy + (e.rawY.toInt() - y0)
                    runCatching { wm.updateViewLayout(v, lp) }
                    true
                }
                else -> false
            }
        }
        wm.addView(v, lp)
        panel = v
    }

    private fun startEngine(i: Intent) {
        val code = i.getIntExtra("code", 0)
        @Suppress("DEPRECATION")
        val data = i.getParcelableExtra<Intent>("data") ?: return

        val mpm = getSystemService(MediaProjectionManager::class.java)
        engine?.stop()
        projection?.unregisterCallback(cb)

        val p = mpm.getMediaProjection(code, data) ?: return
        p.registerCallback(cb, Handler(Looper.getMainLooper()))
        projection = p

        val inj: TouchInjector? = when {
            RootInjector.ok() -> RootInjector()
            else -> A11yInjector.instance
        }
        if (inj == null) return
        engine = AimEngine(this, p, inj).also { it.start() }
    }

    private fun notification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH, "Crosshair", NotificationManager.IMPORTANCE_LOW)
        )
        return Notification.Builder(this, CH)
            .setContentTitle("Crosshair activo")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        engine?.stop()
        cross?.let { runCatching { wm.removeView(it) } }
        panel?.let { runCatching { wm.removeView(it) } }
        super.onDestroy()
    }

    companion object {
        const val A_START = "start"
        const val A_REFRESH = "refresh"
        const val A_PROJ = "proj"
        const val A_STOP = "stop"
        private const val CH = "crosshair"
        private const val NID = 1
    }
}
