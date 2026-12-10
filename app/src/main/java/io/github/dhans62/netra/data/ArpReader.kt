package io.github.dhans62.netra.data

import java.io.File

/**
 * Mencoba membaca tabel ARP (IP -> MAC) dengan dua cara. Di Android 10+ keduanya sering
 * diblokir, jadi hasilnya dilaporkan apa adanya lewat [Result.status].
 */
class ArpReader {

    data class Result(val macs: Map<String, String>, val status: String)

    fun read(): Result {
        val macs = LinkedHashMap<String, String>()
        val notes = mutableListOf<String>()

        try {
            File("/proc/net/arp").useLines { lines ->
                lines.drop(1).forEach { line ->
                    val p = line.trim().split(Regex("\\s+"))
                    if (p.size >= 4 && p[3].length == 17 && p[3] != "00:00:00:00:00:00") {
                        macs[p[0]] = p[3].uppercase()
                    }
                }
            }
            notes += "ARP ${macs.size} entri"
        } catch (e: Exception) {
            notes += "ARP ditolak"
        }

        if (macs.isEmpty()) {
            try {
                val proc = ProcessBuilder("/system/bin/ip", "neigh", "show")
                    .redirectErrorStream(true)
                    .start()
                val text = proc.inputStream.bufferedReader().readText()
                proc.waitFor()
                val re = Regex("^(\\d+\\.\\d+\\.\\d+\\.\\d+)\\s.*lladdr\\s+([0-9a-fA-F:]{17})")
                text.lineSequence().forEach { l ->
                    re.find(l)?.let { macs[it.groupValues[1]] = it.groupValues[2].uppercase() }
                }
                notes += "ip neigh ${macs.size} entri"
            } catch (e: Exception) {
                notes += "ip neigh ditolak"
            }
        }
        return Result(macs, notes.joinToString(" \u00b7 "))
    }
}
