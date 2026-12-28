package com.venice.crosshair.inject

class RootInjector : TouchInjector {

    private val proc = Runtime.getRuntime().exec("su")
    private val out = proc.outputStream.bufferedWriter()

    override fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long) {
        runCatching {
            out.write("input swipe ${x1.toInt()} ${y1.toInt()} ${x2.toInt()} ${y2.toInt()} $ms\n")
            out.flush()
        }
    }

    companion object {
        @Volatile private var cached = false
        fun ok(): Boolean {
            if (cached) return true
            cached = runCatching {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
                p.waitFor() == 0 && p.inputStream.bufferedReader().readText().contains("uid=0")
            }.getOrDefault(false)
            return cached
        }
    }
}
