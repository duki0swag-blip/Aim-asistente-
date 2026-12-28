package com.venice.crosshair

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class CrosshairView(c: Context) : View(c) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(0, 230, 90)
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val gap = 6f
        val len = 14f
        canvas.drawLine(cx - gap - len, cy, cx - gap, cy, p)
        canvas.drawLine(cx + gap, cy, cx + gap + len, cy, p)
        canvas.drawLine(cx, cy - gap - len, cx, cy - gap, p)
        canvas.drawLine(cx, cy + gap, cx, cy + gap + len, p)
        canvas.drawCircle(cx, cy, 1.5f, p.apply { style = Paint.Style.FILL })
    }
}
