package io.github.dhans62.netra.data

import android.content.Context
import android.net.wifi.WifiManager
import io.github.dhans62.netra.domain.UpnpInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.URL

class SsdpDiscovery(private val context: Context) {

    suspend fun discover(durationMs: Long = 3000): Map<String, UpnpInfo> = withContext(Dispatchers.IO) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val lock = wifi.createMulticastLock("netra-ssdp").apply {
            setReferenceCounted(false)
            acquire()
        }
        val found = LinkedHashMap<String, String>() // ip -> LOCATION
        try {
            DatagramSocket().use { sock ->
                sock.soTimeout = 500
                val msg = (
                    "M-SEARCH * HTTP/1.1\r\n" +
                        "HOST: 239.255.255.250:1900\r\n" +
                        "MAN: \"ssdp:discover\"\r\n" +
                        "MX: 2\r\n" +
                        "ST: ssdp:all\r\n\r\n"
                    ).toByteArray()
                val dest = InetSocketAddress(InetAddress.getByName("239.255.255.250"), 1900)
                repeat(2) { sock.send(DatagramPacket(msg, msg.size, dest)) }

                val end = System.currentTimeMillis() + durationMs
                val buf = ByteArray(2048)
                while (System.currentTimeMillis() < end) {
                    try {
                        val pk = DatagramPacket(buf, buf.size)
                        sock.receive(pk)
                        val text = String(pk.data, 0, pk.length)
                        val loc = header(text, "LOCATION")
                        val ip = pk.address.hostAddress
                        if (loc != null && ip != null && ip !in found) found[ip] = loc
                    } catch (e: SocketTimeoutException) {
                        // lanjut menunggu sampai waktu habis
                    }
                }
            }
        } finally {
            if (lock.isHeld) lock.release()
        }

        coroutineScope {
            found.map { (ip, loc) -> async { fetchInfo(ip, loc)?.let { ip to it } } }
                .awaitAll()
                .filterNotNull()
                .toMap()
        }
    }

    private fun header(text: String, name: String): String? =
        text.lineSequence()
            .firstOrNull { it.startsWith("$name:", ignoreCase = true) }
            ?.substringAfter(':')
            ?.trim()

    private fun fetchInfo(ip: String, location: String): UpnpInfo? = try {
        val url = URL(location)
        // Hanya ambil deskripsi dari host yang menjawab, bukan alamat lain.
        if (url.host != ip) {
            null
        } else {
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 1500
            c.readTimeout = 1500
            val xml = c.inputStream.bufferedReader().use { it.readText() }.take(60_000)
            UpnpInfo(tag(xml, "friendlyName"), tag(xml, "manufacturer"), tag(xml, "modelName"))
        }
    } catch (e: Exception) {
        null
    }

    private fun tag(xml: String, name: String): String? =
        Regex("<$name>(.*?)</$name>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.get(1)?.trim()
            ?.replace("&amp;", "&")
            ?.takeIf { it.isNotEmpty() }
}
