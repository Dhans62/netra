package io.github.dhans62.netra.data

import io.github.dhans62.netra.domain.NetbiosInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

/** Query NBSTAT (UDP 137) ke semua alamat. Windows dan Samba menjawab dengan nama komputer dan MAC. */
class NetbiosScanner {

    suspend fun sweep(prefix: String, durationMs: Long = 2000): Map<String, NetbiosInfo> =
        withContext(Dispatchers.IO) {
            val out = LinkedHashMap<String, NetbiosInfo>()
            DatagramSocket().use { sock ->
                sock.soTimeout = 300
                val q = query()
                for (o in 1..254) {
                    try {
                        sock.send(DatagramPacket(q, q.size, InetAddress.getByName(prefix + o), 137))
                    } catch (e: Exception) {
                        // lewati alamat yang gagal dikirimi
                    }
                }
                val end = System.currentTimeMillis() + durationMs
                val buf = ByteArray(1024)
                while (System.currentTimeMillis() < end) {
                    try {
                        val pk = DatagramPacket(buf, buf.size)
                        sock.receive(pk)
                        val ip = pk.address.hostAddress ?: continue
                        parse(pk.data, pk.length)?.let { out[ip] = it }
                    } catch (e: SocketTimeoutException) {
                        // lanjut menunggu
                    }
                }
            }
            out
        }

    private fun query(): ByteArray {
        val b = ByteArrayOutputStream()
        b.write(byteArrayOf(0x13, 0x37))
        b.write(byteArrayOf(0, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        b.write(0x20)
        b.write(("CK" + "A".repeat(30)).toByteArray())
        b.write(0)
        b.write(byteArrayOf(0, 0x21, 0, 1))
        return b.toByteArray()
    }

    private fun parse(d: ByteArray, len: Int): NetbiosInfo? {
        if (len < 57) return null
        var i = 12
        if ((d[i].toInt() and 0xC0) == 0xC0) {
            i += 2
        } else {
            while (i < len && d[i].toInt() != 0) i += (d[i].toInt() and 0xFF) + 1
            i += 1
        }
        i += 10
        if (i >= len) return null
        val n = d[i].toInt() and 0xFF
        i++
        var name: String? = null
        for (k in 0 until n) {
            if (i + 18 > len) break
            val nm = String(d, i, 15, Charsets.ISO_8859_1).trim()
            val suffix = d[i + 15].toInt() and 0xFF
            val flags = ((d[i + 16].toInt() and 0xFF) shl 8) or (d[i + 17].toInt() and 0xFF)
            if (name == null && suffix == 0 && (flags and 0x8000) == 0 && nm.isNotEmpty()) name = nm
            i += 18
        }
        var mac: String? = null
        if (i + 6 <= len) {
            val b = d.copyOfRange(i, i + 6)
            if (b.any { it.toInt() != 0 }) mac = b.joinToString(":") { "%02X".format(it.toInt() and 0xFF) }
        }
        return if (name == null && mac == null) null else NetbiosInfo(name, mac)
    }
}
