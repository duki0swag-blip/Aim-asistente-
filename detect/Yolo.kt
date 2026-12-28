package com.venice.crosshair.detect

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Carga assets/enemy.tflite (YOLOv8 de 1 clase, exportado con imgsz=320).
 * Si el asset no existe devuelve null y la app sigue funcionando sin corrección.
 */
object Yolo {

    private const val INPUT = 320
    private const val CONF = 0.45f

    private var interp: Interpreter? = null
    private var tried = false

    private fun get(ctx: Context): Interpreter? {
        if (!tried) {
            tried = true
            interp = runCatching {
                val bytes = ctx.assets.open("enemy.tflite").readBytes()
                val buf = ByteBuffer.allocateDirect(bytes.size)
                    .order(ByteOrder.nativeOrder())
                    .apply { put(bytes); rewind() }
                Interpreter(buf, Interpreter.Options().apply { setNumThreads(2) })
            }.getOrNull()
        }
        return interp
    }

    fun detectEnemy(ctx: Context, src: Bitmap): RectF? {
        val it = get(ctx) ?: return null

        val inBuf = ByteBuffer.allocateDirect(INPUT * INPUT * 3 * 4)
            .order(ByteOrder.nativeOrder())
        val small = Bitmap.createScaledBitmap(src, INPUT, INPUT, true)
        val px = IntArray(INPUT * INPUT)
        small.getPixels(px, 0, INPUT, 0, 0, INPUT, INPUT)
        for (v in px) {
            inBuf.putFloat((v shr 16 and 0xFF) / 255f)
            inBuf.putFloat((v shr 8 and 0xFF) / 255f)
            inBuf.putFloat((v and 0xFF) / 255f)
        }
        inBuf.rewind()

        val shape = it.getOutputTensor(0).shape()          // [1, 4+clases, anclas]
        val rows = shape[1]
        val anchors = shape[2]
        val out = Array(1) { Array(rows) { FloatArray(anchors) } }
        it.run(inBuf, out)

        var best = CONF
        var bi = -1
        for (a in 0 until anchors) {
            for (c in 4 until rows) {
                val s = out[0][c][a]
                if (s > best) { best = s; bi = a }
            }
        }
        if (bi < 0) return null

        val cx = out[0][0][bi] * src.width
        val cy = out[0][1][bi] * src.height
        val w = out[0][2][bi] * src.width
        val h = out[0][3][bi] * src.height
        return RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
    }
}
