package io.github.dhans62.netra.data

import android.content.Context
import android.net.ConnectivityManager
import io.github.dhans62.netra.domain.NetInfo
import java.net.Inet4Address

class NetworkInfoProvider(private val context: Context) {

    fun current(): NetInfo? {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val network = cm.activeNetwork ?: return null
        val props = cm.getLinkProperties(network) ?: return null

        val addr = props.linkAddresses.firstOrNull {
            it.address is Inet4Address && !it.address.isLoopbackAddress
        } ?: return null
        val ip = addr.address.hostAddress ?: return null

        val gateway = props.routes
            .firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress

        val dns = props.dnsServers
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }

        return NetInfo(ip, addr.prefixLength, gateway, dns)
    }
}
