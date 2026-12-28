package com.venice.crosshair

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.PixelFormat
import com.venice.crosshair.detect.HeadDetector
import com.venice.crosshair.inject.TouchInjector
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot

class AimEngine(
    private val ctx: Context,
    private val projection: MediaProjection,
    private val injector: TouchInjector,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var vd: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var last = 0L
    private var busy = false

    private val dm get() = ctx.resources.displayMetrics

    fun start() {
        val w = dm.widthPixels / 2
        val h = dm.heightPixels / 2
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        vd = projection.createVirtualDisplay(
            "cap", w, h, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, handler
        )
        reader!!.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            val now = SystemClock.uptimeMillis()
            if (busy || !Prefs.aim(ctx) || now - last < COOLDOWN) {
                img.close(); return@setOnImageAvailableListener
            }
            busy = true
            val plane = img.planes[0]
            val stride = plane.rowStride / plane.pixelStride
            val wide = Bitmap.createBitmap(stride, img.height, Bitmap.Config.ARGB_8888)
            wide.copyPixelsFromBuffer(plane.buffer)
            val frame = Bitmap.createBitmap(wide, 0, 0, img.width, img.height)
            val cw = img.width; val ch = img.height
            img.close()
            worker.execute {
                runCatching { process(frame, cw, ch) }
                busy = false
            }
        }, handler)
    }

    private fun process(frame: Bitmap, cw: Int, ch: Int) {
        val scale = dm.widthPixels.toFloat() / cw
        // solo el centro de la pantalla
        val crop = Bitmap.createBitmap(frame, cw / 4, ch / 4, cw / 2, ch / 2)
        val head = HeadDetector.detect(ctx, crop) ?: return
        val box = RectF(
            (cw / 4f + head.left) * scale,
            (ch / 4f + head.top) * scale,
            (cw / 4f + head.right) * scale,
            (ch / 4f + head.bottom) * scale
        )
        decide(box)
    }

    private fun decide(head: RectF) {
        val cx = dm.widthPixels / 2f
        val cy = dm.heightPixels / 2f
        val dx = cx - head.centerX()
        val dy = cy - head.centerY()

        // zona de tolerancia: proporcional al tamaño de la cabeza en pantalla
        if (hypot(dx, dy) > head.height() * TOLERANCE) return

        val g = Prefs.gain(ctx)
        val mx = (dx * g).coerceIn(-MAX, MAX)
        val my = (dy * g).coerceIn(-MAX, MAX)
        if (abs(mx) < 2f && abs(my) < 2f) return

        last = SystemClock.uptimeMillis()
        injector.swipe(cx, cy, cx + mx, cy + my, 45)
    }

    fun stop() {
        reader?.setOnImageAvailableListener(null, null)
        reader?.close(); reader = null
        vd?.release(); vd = null
        worker.shutdownNow()
    }

    private companion object {
        const val COOLDOWN = 180L
        const val TOLERANCE = 0.9f
        const val MAX = 90f
    }
}
