package io.github.dhans62.netra.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.dhans62.netra.data.LabelStore
import io.github.dhans62.netra.data.MdnsDiscovery
import io.github.dhans62.netra.data.NetworkInfoProvider
import io.github.dhans62.netra.data.PortScanner
import io.github.dhans62.netra.data.SsdpDiscovery
import io.github.dhans62.netra.data.SubnetScanner
import io.github.dhans62.netra.domain.Device
import io.github.dhans62.netra.domain.Enrichment
import io.github.dhans62.netra.domain.MdnsInfo
import io.github.dhans62.netra.domain.NetInfo
import io.github.dhans62.netra.domain.UpnpInfo
import io.github.dhans62.netra.domain.labelKeys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DevicesState(
    val info: NetInfo? = null,
    val devices: Map<Int, Device> = emptyMap(),
    val enrich: Map<String, Enrichment> = emptyMap(),
    val labels: Map<String, String> = emptyMap(),
    val scanning: Boolean = false,
    val selected: Int? = null,
    val ports: List<Int>? = null,
    val portsLoading: Boolean = false,
)

class DevicesViewModel(app: Application) : AndroidViewModel(app) {

    private val provider = NetworkInfoProvider(app)
    private val scanner = SubnetScanner()
    private val ssdp = SsdpDiscovery(app)
    private val mdns = MdnsDiscovery(app)
    private val portScanner = PortScanner()
    private val labelStore = LabelStore(app)

    private val _state = MutableStateFlow(DevicesState(labels = labelStore.all()))
    val state: StateFlow<DevicesState> = _state.asStateFlow()

    private var job: Job? = null
    private var portJob: Job? = null

    init {
        scan()
    }

    fun scan() {
        job?.cancel()
        portJob?.cancel()
        val info = provider.current()
        if (info == null) {
            _state.update { DevicesState(labels = it.labels) }
            return
        }
        _state.update { DevicesState(info = info, scanning = true, labels = it.labels) }
        job = viewModelScope.launch {
            coroutineScope {
                launch {
                    scanner.scan(info).collect { d ->
                        _state.update { it.copy(devices = it.devices + (d.octet to d)) }
                    }
                }
                launch { safe { ssdp.discover() }?.let { mergeUpnp(it) } }
                launch { safe { mdns.discover() }?.let { mergeMdns(it) } }
            }
            _state.update { it.copy(scanning = false) }
        }
    }

    private suspend fun <T> safe(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun mergeUpnp(found: Map<String, UpnpInfo>) = _state.update { s ->
        val en = s.enrich.toMutableMap()
        found.forEach { (ip, u) ->
            val vendor = listOfNotNull(u.manufacturer, u.model).joinToString(" ").ifBlank { null }
            en[ip] = (en[ip] ?: Enrichment()).copy(upnpName = u.name, vendor = vendor)
        }
        s.copy(enrich = en, devices = s.withDiscovered(found.keys))
    }

    private fun mergeMdns(found: Map<String, MdnsInfo>) = _state.update { s ->
        val en = s.enrich.toMutableMap()
        found.forEach { (ip, m) ->
            en[ip] = (en[ip] ?: Enrichment()).copy(mdnsName = m.name, services = m.services)
        }
        s.copy(enrich = en, devices = s.withDiscovered(found.keys))
    }

    /** Perangkat yang memblokir probe tapi menjawab SSDP/mDNS tetap masuk daftar. */
    private fun DevicesState.withDiscovered(ips: Collection<String>): Map<Int, Device> {
        val prefix = info?.ip?.substringBeforeLast('.')?.plus(".") ?: return devices
        val m = devices.toMutableMap()
        for (ip in ips) {
            if (!ip.startsWith(prefix)) continue
            val o = ip.substringAfterLast('.').toIntOrNull() ?: continue
            if (o !in m) m[o] = Device(o, ip, null, 0, false)
        }
        return m
    }

    fun select(octet: Int?) {
        portJob?.cancel()
        _state.update { it.copy(selected = octet, ports = null, portsLoading = octet != null) }
        val ip = octet?.let { _state.value.devices[it]?.ip } ?: return
        portJob = viewModelScope.launch {
            val r = safe { portScanner.scan(ip) } ?: emptyList()
            _state.update { if (it.selected == octet) it.copy(ports = r, portsLoading = false) else it }
        }
    }

    fun rescanPorts() = select(_state.value.selected)

    fun saveLabel(d: Device, label: String) {
        val keys = labelKeys(d, _state.value.enrich[d.ip])
        labelStore.set(keys, label)
        _state.update { it.copy(labels = labelStore.all()) }
    }
}
