package io.github.dhans62.netra.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import io.github.dhans62.netra.domain.MdnsInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.resume

class MdnsDiscovery(context: Context) {

    private val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager

    private val types = listOf(
        "_googlecast._tcp", "_airplay._tcp", "_http._tcp", "_ipp._tcp",
        "_printer._tcp", "_ssh._tcp", "_smb._tcp", "_workstation._tcp",
    )

    suspend fun discover(durationMs: Long = 4000): Map<String, MdnsInfo> = withContext(Dispatchers.IO) {
        val queue = ConcurrentLinkedQueue<NsdServiceInfo>()
        val listeners = types.map { type ->
            val l = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    queue.add(serviceInfo)
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            try {
                nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, l)
            } catch (e: Exception) {
                // abaikan tipe yang gagal dimulai
            }
            l
        }

        delay(durationMs)
        listeners.forEach {
            try {
                nsd.stopServiceDiscovery(it)
            } catch (e: Exception) {
                // sudah berhenti
            }
        }

        // resolveService tidak boleh jalan bersamaan di Android lama, jadi satu per satu.
        val names = LinkedHashMap<String, String>()
        val services = LinkedHashMap<String, MutableSet<String>>()
        for (si in queue.toList().distinctBy { it.serviceName + it.serviceType }) {
            val r = resolve(si) ?: continue
            val host = r.host
            if (host !is Inet4Address) continue
            val ip = host.hostAddress ?: continue
            if (ip !in names) names[ip] = r.serviceName
            val type = r.serviceType.trim('.').removePrefix("_").substringBefore('.')
            services.getOrPut(ip) { linkedSetOf() }.add(type)
        }
        names.mapValues { (ip, name) -> MdnsInfo(name, services[ip].orEmpty().toList()) }
    }

    private suspend fun resolve(si: NsdServiceInfo): NsdServiceInfo? =
        withTimeoutOrNull(1500) {
            suspendCancellableCoroutine { cont ->
                nsd.resolveService(si, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        if (cont.isActive) cont.resume(null)
                    }
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        if (cont.isActive) cont.resume(serviceInfo)
                    }
                })
            }
        }
}
