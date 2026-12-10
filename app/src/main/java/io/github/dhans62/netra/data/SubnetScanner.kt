package io.github.dhans62.netra.data

import android.os.Build
import io.github.dhans62.netra.domain.Device
import io.github.dhans62.netra.domain.NetInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Memindai 254 alamat di /24 milik HP. Setiap perangkat yang hidup dikirim dua kali:
 * pertama tanpa hostname (cepat), lalu lagi dengan hostname jika reverse DNS berhasil.
 */
class SubnetScanner {

    private val ports = intArrayOf(80, 443, 22, 445, 8080)

    fun scan(info: NetInfo, timeoutMs: Int = 300): Flow<Device> = channelFlow {
        val prefix = info.ip.substringBeforeLast('.') + "."
        val self = info.ip.substringAfterLast('.').toInt()
        val gate = Semaphore(100)

        for (o in 1..254) {
            launch(Dispatchers.IO) {
                val ip = prefix + o
                if (o == self) {
                    send(Device(o, ip, Build.MODEL, 0, true))
                    return@launch
                }
                val ms = gate.withPermit { probe(ip, timeoutMs) } ?: return@launch
                send(Device(o, ip, null, ms, false))
                val host = reverse(ip)
                if (host != null) send(Device(o, ip, host, ms, false))
            }
        }
    }

    private fun probe(ip: String, timeoutMs: Int): Long? {
        val addr = InetAddress.getByName(ip)
        val t0 = System.nanoTime()
        var alive = try {
            addr.isReachable(timeoutMs)
        } catch (e: Exception) {
            false
        }
        if (!alive) {
            for (p in ports) {
                try {
                    Socket().use { it.connect(InetSocketAddress(addr, p), timeoutMs) }
                    alive = true
                } catch (e: ConnectException) {
                    // Ditolak berarti host ada dan menjawab.
                    if (e.message?.contains("refused", ignoreCase = true) == true) alive = true
                } catch (e: Exception) {
                    // abaikan: timeout atau tidak ada rute
                }
                if (alive) break
            }
        }
        return if (alive) (System.nanoTime() - t0) / 1_000_000 else null
    }

    private fun reverse(ip: String): String? = try {
        val h = InetAddress.getByName(ip).canonicalHostName
        if (h == ip) null else h
    } catch (e: Exception) {
        null
    }
}
