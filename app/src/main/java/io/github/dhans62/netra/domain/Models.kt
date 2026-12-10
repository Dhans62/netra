package io.github.dhans62.netra.domain

data class NetInfo(
    val ip: String,
    val prefix: Int,
    val gateway: String?,
    val dns: List<String>,
)

data class Device(
    val octet: Int,
    val ip: String,
    val hostname: String?,
    val latencyMs: Long,
    val isSelf: Boolean,
)

/** Info tambahan dari SSDP/UPnP dan mDNS, dikunci per alamat IP. */
data class Enrichment(
    val upnpName: String? = null,
    val vendor: String? = null,
    val mdnsName: String? = null,
    val services: List<String> = emptyList(),
    val netbiosName: String? = null,
    val mac: String? = null,
)

data class UpnpInfo(val name: String?, val manufacturer: String?, val model: String?)

data class MdnsInfo(val name: String, val services: List<String>)

data class NetbiosInfo(val name: String?, val mac: String?)

data class Resolved(val name: String?, val source: String?)

fun resolveName(d: Device, e: Enrichment?, gateway: String?): Resolved {
    val up = e?.upnpName
    val md = e?.mdnsName
    val nb = e?.netbiosName
    val host = d.hostname
    return when {
        up != null -> Resolved(up, "UPnP")
        md != null -> Resolved(md, "mDNS")
        nb != null -> Resolved(nb, "NetBIOS")
        host != null -> Resolved(host, if (d.isSelf) "Perangkat ini" else "DNS")
        d.ip == gateway -> Resolved("Router", "Gateway")
        else -> Resolved(null, null)
    }
}

/** Kunci label, urut dari yang paling stabil. Kunci pertama dipakai saat menyimpan. */
fun labelKeys(d: Device, e: Enrichment?): List<String> =
    listOfNotNull(d.hostname, e?.mdnsName, e?.upnpName, e?.netbiosName, "ip:${d.ip}")

/** MAC acak/privat: bit "locally administered" menyala (digit kedua 2, 6, A, atau E). */
fun isRandomMac(mac: String): Boolean = mac.length > 1 && mac[1].uppercaseChar() in "26AE"

val PORT_NAMES: Map<Int, String> = mapOf(
    21 to "FTP",
    22 to "SSH",
    23 to "Telnet",
    53 to "DNS",
    80 to "HTTP",
    139 to "NetBIOS",
    443 to "HTTPS",
    445 to "SMB (berbagi file)",
    515 to "LPD (printer)",
    631 to "IPP (printer)",
    3389 to "Remote Desktop",
    5000 to "HTTP alternatif",
    8000 to "HTTP alternatif",
    8001 to "Samsung remote",
    8002 to "Samsung remote (TLS)",
    8008 to "Cast",
    8009 to "Cast (TLS)",
    8080 to "HTTP alternatif",
    8443 to "HTTPS alternatif",
    9100 to "Cetak langsung",
)

val COMMON_PORTS: List<Int> = PORT_NAMES.keys.sorted()

fun webUrl(ip: String, ports: List<Int>): String? {
    val http = listOf(80, 8080, 8000, 5000).firstOrNull { it in ports }
    if (http != null) return "http://$ip" + if (http == 80) "" else ":$http"
    val https = listOf(443, 8443).firstOrNull { it in ports } ?: return null
    return "https://$ip" + if (https == 443) "" else ":$https"
}

enum class DeviceType { Router, Computer, Phone, Tv, Printer, Server, Unknown }

/** Tebakan tipe dari info yang ada. Sengaja sederhana: kalau ragu, hasilnya Unknown. */
fun deviceType(d: Device, e: Enrichment?, name: String?, isGateway: Boolean): DeviceType {
    if (isGateway) return DeviceType.Router
    val services = e?.services.orEmpty()
    val text = listOfNotNull(name, e?.vendor, e?.upnpName).joinToString(" ").lowercase()
    fun has(vararg k: String) = k.any { it in text }
    return when {
        d.isSelf -> DeviceType.Phone
        services.any { it == "ipp" || it == "printer" } ||
            has("printer", "laserjet", "pixma", "epson", "canon", "brother", "deskjet") -> DeviceType.Printer
        services.any { it == "googlecast" || it == "airplay" } ||
            has("smart tv", "-tv", "tv-", " tv", "bravia", "chromecast", "roku") -> DeviceType.Tv
        has("router", "gateway", "tp-link", "totolink", "mikrotik", "ubiquiti") -> DeviceType.Router
        e?.netbiosName != null || services.any { it == "smb" || it == "workstation" } ||
            has("desktop", "laptop", "windows", "macbook", "imac") -> DeviceType.Computer
        services.any { it == "ssh" } || has("raspberry", "synology", "qnap", "ubuntu", "debian") -> DeviceType.Server
        has("android", "iphone", "ipad", "galaxy", "pixel", "redmi", "xiaomi", "itel", "oppo", "vivo", "realme") -> DeviceType.Phone
        else -> DeviceType.Unknown
    }
}
