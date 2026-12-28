package com.venice.crosshair.inject

interface TouchInjector {
    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long)
}
