package com.venice.crosshair.detect

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF

object HeadDetector {

    /** Caja de cabeza estimada: 18% superior del cuerpo, con margen hacia arriba. */
    fun detect(ctx: Context, frame: Bitmap): RectF? {
        val body = Yolo.detectEnemy(ctx, frame) ?: return null
        val h = body.height() * 0.18f
        return RectF(
            body.centerX() - h * 0.55f,
            body.top - h * 0.20f,
            body.centerX() + h * 0.55f,
            body.top + h
        )
    }
}
