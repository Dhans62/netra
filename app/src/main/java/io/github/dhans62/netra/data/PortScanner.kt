package io.github.dhans62.netra.data

import io.github.dhans62.netra.domain.COMMON_PORTS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.InetSocketAddress
import java.net.Socket

class PortScanner {

    suspend fun scan(
        ip: String,
        ports: List<Int> = COMMON_PORTS,
        timeoutMs: Int = 500,
    ): List<Int> = coroutineScope {
        ports.map { p -> async(Dispatchers.IO) { if (isOpen(ip, p, timeoutMs)) p else null } }
            .awaitAll()
            .filterNotNull()
            .sorted()
    }

    private fun isOpen(ip: String, port: Int, timeoutMs: Int): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(ip, port), timeoutMs) }
        true
    } catch (e: Exception) {
        false
    }
}
