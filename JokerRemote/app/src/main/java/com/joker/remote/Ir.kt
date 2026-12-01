package com.joker.remote

import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object Ir {
    fun hex(b: ByteArray): String = b.joinToString("") { "%02x".format(it) }
    fun unhex(s: String): ByteArray {
        val c = s.trim()
        return ByteArray(c.length / 2) { c.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    /** Microsecond mark/space list -> Broadlink IR packet. */
    fun toBroadlink(durations: List<Int>): ByteArray {
        val body = ByteArrayOutputStream()
        for (us in durations) {
            val n = (us * 269.0 / 8192.0).roundToInt().coerceAtLeast(1)
            if (n > 255) {
                body.write(0); body.write(n shr 8); body.write(n and 0xff)
            } else body.write(n)
        }
        body.write(0x0d); body.write(0x05)
        val b = body.toByteArray()
        val out = ByteArrayOutputStream()
        out.write(0x26); out.write(0); out.write(b.size and 0xff); out.write(b.size shr 8)
        out.write(b)
        return out.toByteArray()
    }

    /** Broadlink IR packet -> microsecond mark/space list (for a phone's own IR emitter). */
    fun toDurations(data: ByteArray): IntArray? {
        if (data.size < 6 || data[0] != 0x26.toByte()) return null
        val len = (data[2].toInt() and 0xff) or ((data[3].toInt() and 0xff) shl 8)
        var end = minOf(4 + len, data.size)
        if (end >= 6 && data[end - 2] == 0x0d.toByte() && data[end - 1] == 0x05.toByte()) end -= 2
        val out = ArrayList<Int>()
        var i = 4
        while (i < end) {
            var v = data[i].toInt() and 0xff
            i++
            if (v == 0) {
                if (i + 1 >= data.size) break
                v = ((data[i].toInt() and 0xff) shl 8) or (data[i + 1].toInt() and 0xff)
                i += 2
            }
            out.add((v * 8192.0 / 269.0).roundToInt())
        }
        return if (out.size >= 2) out.toIntArray() else null
    }

    /** Standard NEC frame (used by a large share of satellite receivers). */
    fun nec(address: Int, command: Int): List<Int> {
        val d = ArrayList<Int>()
        d.add(9000); d.add(4500)
        val word = (address and 0xff) or ((address.inv() and 0xff) shl 8) or
            ((command and 0xff) shl 16) or ((command.inv() and 0xff) shl 24)
        for (i in 0 until 32) {
            d.add(560)
            d.add(if ((word shr i) and 1 == 1) 1690 else 560)
        }
        d.add(560); d.add(20000)
        return d
    }
}
