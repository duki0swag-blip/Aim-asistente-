package com.venice.crosshair

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun crosshair(c: Context) = sp(c).getBoolean("crosshair", true)
    fun setCrosshair(c: Context, v: Boolean) = sp(c).edit().putBoolean("crosshair", v).apply()

    // el toggle escondido
    fun aim(c: Context) = sp(c).getBoolean("aim", false)
    fun setAim(c: Context, v: Boolean) = sp(c).edit().putBoolean("aim", v).apply()

    fun gain(c: Context) = sp(c).getFloat("gain", 0.70f)
    fun setGain(c: Context, v: Float) = sp(c).edit().putFloat("gain", v).apply()
}
