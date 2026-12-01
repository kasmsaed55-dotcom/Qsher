package com.joker.remote

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Calendar
import java.util.TimeZone
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Minimal local-network client for Broadlink RM mini / RM pro / RM4 IR hubs. */
class Broadlink(val ip: String, val devType: Int, val mac: ByteArray) {

    private var key = DEF_KEY.copyOf()
    private var devId = 0
    private var count = (Math.random() * 0xffff).toInt()
    private var authed = false
    private var useRm4 = devType in RM4_TYPES

    private fun cipher(mode: Int): Cipher {
        val c = Cipher.getInstance("AES/CBC/NoPadding")
        c.init(mode, SecretKeySpec(key, "AES"), IvParameterSpec(IV))
        return c
    }

    private fun pad16(b: ByteArray): ByteArray {
        val pad = (16 - b.size % 16) % 16
        return if (pad == 0) b else b + ByteArray(pad)
    }

    private fun enc(b: ByteArray): ByteArray = cipher(Cipher.ENCRYPT_MODE).doFinal(pad16(b))

    private fun dec(b: ByteArray): ByteArray {
        val l = b.size - b.size % 16
        if (l <= 0) return ByteArray(0)
        return cipher(Cipher.DECRYPT_MODE).doFinal(b, 0, l)
    }

    private fun sendPacket(cmd: Int, payload: ByteArray): ByteArray {
        count = (count + 1) and 0xffff
        val padded = pad16(payload)
        val head = ByteArray(0x38)
        val magic = intArrayOf(0x5a, 0xa5, 0xaa, 0x55, 0x5a, 0xa5, 0xaa, 0x55)
        for (i in 0..7) head[i] = magic[i].toByte()
        head[0x24] = devType.toByte(); head[0x25] = (devType shr 8).toByte()
        head[0x26] = cmd.toByte(); head[0x27] = (cmd shr 8).toByte()
        head[0x28] = count.toByte(); head[0x29] = (count shr 8).toByte()
        System.arraycopy(mac, 0, head, 0x2a, 6)
        head[0x30] = devId.toByte(); head[0x31] = (devId shr 8).toByte()
        head[0x32] = (devId shr 16).toByte(); head[0x33] = (devId shr 24).toByte()
        val pc = checksum(padded)
        head[0x34] = pc.toByte(); head[0x35] = (pc shr 8).toByte()
        val full = head + enc(padded)
        val c = checksum(full)
        full[0x20] = c.toByte(); full[0x21] = (c shr 8).toByte()

        DatagramSocket().use { s ->
            s.soTimeout = 3000
            val addr = InetAddress.getByName(ip)
            s.send(DatagramPacket(full, full.size, addr, 80))
            val buf = ByteArray(2048)
            val rp = DatagramPacket(buf, buf.size)
            s.receive(rp)
            return buf.copyOf(rp.length)
        }
    }

    private fun errCode(r: ByteArray): Int =
        if (r.size < 0x24) -1 else (r[0x22].toInt() and 0xff) or ((r[0x23].toInt() and 0xff) shl 8)

    @Synchronized
    private fun ensureAuth() {
        if (authed) return
        key = DEF_KEY.copyOf()
        val p = ByteArray(0x50)
        for (i in 0x04..0x12) p[i] = 0x31
        p[0x1e] = 1
        p[0x2d] = 1
        "Test 1".toByteArray().copyInto(p, 0x30)
        val r = sendPacket(0x65, p)
        if (errCode(r) != 0 || r.size < 0x38 + 16) throw IllegalStateException("auth failed")
        val d = dec(r.copyOfRange(0x38, r.size))
        devId = (d[0].toInt() and 0xff) or ((d[1].toInt() and 0xff) shl 8) or
            ((d[2].toInt() and 0xff) shl 16) or ((d[3].toInt() and 0xff) shl 24)
        key = d.copyOfRange(4, 20)
        authed = true
    }

    /** Returns payload data (possibly empty) on success, null when the hub reports an error. */
    private fun exchange(cmd: Int, data: ByteArray, rm4: Boolean): ByteArray? {
        val payload = if (rm4) {
            val b = ByteBuffer.allocate(6 + data.size).order(ByteOrder.LITTLE_ENDIAN)
            b.putShort((data.size + 4).toShort())
            b.putInt(cmd)
            b.put(data)
            b.array()
        } else {
            byteArrayOf(cmd.toByte(), 0, 0, 0) + data
        }
        val r = sendPacket(0x6a, payload)
        if (errCode(r) != 0) return null
        val d = dec(r.copyOfRange(0x38, r.size))
        return if (rm4) {
            if (d.size < 6) ByteArray(0) else {
                val l = (d[0].toInt() and 0xff) or ((d[1].toInt() and 0xff) shl 8)
                d.copyOfRange(6, minOf(l + 2, d.size).coerceAtLeast(6))
            }
        } else {
            if (d.size < 4) ByteArray(0) else d.copyOfRange(4, d.size)
        }
    }

    private fun run(cmd: Int, data: ByteArray): ByteArray? {
        ensureAuth()
        val first = exchange(cmd, data, useRm4)
        if (first != null) return first
        val second = exchange(cmd, data, !useRm4)
        if (second != null) useRm4 = !useRm4
        return second
    }

    fun reset() { authed = false }

    fun sendIr(data: ByteArray): Boolean = try {
        run(2, data) != null
    } catch (e: Exception) { authed = false; throw e }

    fun enterLearning(): Boolean = try {
        run(3, ByteArray(0)) != null
    } catch (e: Exception) { authed = false; throw e }

    /** Learned IR data, or null if nothing captured yet. */
    fun checkData(): ByteArray? {
        val d = run(4, ByteArray(0)) ?: return null
        return if (d.size > 8 && d[0] == 0x26.toByte()) d else null
    }

    companion object {
        private val DEF_KEY = intArrayOf(
            0x09, 0x76, 0x28, 0x34, 0x3f, 0xe9, 0x9e, 0x23,
            0x76, 0x5c, 0x15, 0x13, 0xac, 0xcf, 0x8b, 0x02
        ).map { it.toByte() }.toByteArray()
        private val IV = intArrayOf(
            0x56, 0x2e, 0x17, 0x99, 0x6d, 0x09, 0x3d, 0x28,
            0xdd, 0xb3, 0xba, 0x69, 0x5a, 0x2e, 0x6f, 0x58
        ).map { it.toByte() }.toByteArray()

        private val RM4_TYPES = setOf(
            0x51da, 0x520b, 0x5213, 0x5218, 0x5f36, 0x6026, 0x6070, 0x610e, 0x610f,
            0x6184, 0x61a2, 0x62bc, 0x62be, 0x6364, 0x648d, 0x649b, 0x6508, 0x6539, 0x653a
        )

        private fun checksum(b: ByteArray): Int {
            var s = 0xBEAF
            for (x in b) s += (x.toInt() and 0xff)
            return s and 0xffff
        }

        private fun localIpv4(): ByteArray {
            try {
                for (ni in NetworkInterface.getNetworkInterfaces()) {
                    if (!ni.isUp || ni.isLoopback) continue
                    for (a in ni.inetAddresses) {
                        if (a is java.net.Inet4Address && a.isSiteLocalAddress) return a.address
                    }
                }
            } catch (_: Exception) {}
            return ByteArray(4)
        }

        /** Broadcast discovery; returns every Broadlink device that answers within [waitMs]. */
        fun discover(waitMs: Int = 3500): List<Broadlink> {
            val found = LinkedHashMap<String, Broadlink>()
            val s = DatagramSocket(null)
            try {
                s.reuseAddress = true
                s.broadcast = true
                s.bind(InetSocketAddress(0))
                s.soTimeout = 400
                val p = ByteArray(0x30)
                val tz = TimeZone.getDefault().rawOffset / 3600000
                if (tz < 0) {
                    p[0x08] = (0xff + tz - 1).toByte()
                    p[0x09] = 0xff.toByte(); p[0x0a] = 0xff.toByte(); p[0x0b] = 0xff.toByte()
                } else {
                    p[0x08] = tz.toByte()
                }
                val cal = Calendar.getInstance()
                val year = cal.get(Calendar.YEAR)
                p[0x0c] = year.toByte(); p[0x0d] = (year shr 8).toByte()
                p[0x0e] = cal.get(Calendar.MINUTE).toByte()
                p[0x0f] = cal.get(Calendar.HOUR_OF_DAY).toByte()
                p[0x10] = (year % 100).toByte()
                p[0x11] = ((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1).toByte()
                p[0x12] = cal.get(Calendar.DAY_OF_MONTH).toByte()
                p[0x13] = (cal.get(Calendar.MONTH) + 1).toByte()
                val ipb = localIpv4()
                for (i in 0..3) p[0x18 + i] = ipb[3 - i]
                val port = s.localPort
                p[0x1c] = port.toByte(); p[0x1d] = (port shr 8).toByte()
                p[0x26] = 6
                val c = checksum(p)
                p[0x20] = c.toByte(); p[0x21] = (c shr 8).toByte()

                val targets = listOf("255.255.255.255")
                val end = System.currentTimeMillis() + waitMs
                var lastSend = 0L
                val buf = ByteArray(1024)
                while (System.currentTimeMillis() < end) {
                    if (System.currentTimeMillis() - lastSend > 1000) {
                        for (t in targets) {
                            try { s.send(DatagramPacket(p, p.size, InetAddress.getByName(t), 80)) } catch (_: Exception) {}
                        }
                        lastSend = System.currentTimeMillis()
                    }
                    try {
                        val rp = DatagramPacket(buf, buf.size)
                        s.receive(rp)
                        if (rp.length >= 0x40) {
                            val r = buf.copyOf(rp.length)
                            val type = (r[0x34].toInt() and 0xff) or ((r[0x35].toInt() and 0xff) shl 8)
                            val mac = r.copyOfRange(0x3a, 0x40)
                            val ip = rp.address.hostAddress ?: continue
                            found[ip] = Broadlink(ip, type, mac)
                        }
                    } catch (_: java.net.SocketTimeoutException) {}
                }
            } finally {
                s.close()
            }
            return found.values.toList()
        }
    }
}
