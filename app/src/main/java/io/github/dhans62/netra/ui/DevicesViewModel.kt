package io.github.dhans62.netra.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.dhans62.netra.data.NetworkInfoProvider
import io.github.dhans62.netra.data.SubnetScanner
import io.github.dhans62.netra.domain.Device
import io.github.dhans62.netra.domain.NetInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DevicesState(
    val info: NetInfo? = null,
    val devices: Map<Int, Device> = emptyMap(),
    val scanning: Boolean = false,
)

class DevicesViewModel(app: Application) : AndroidViewModel(app) {

    private val provider = NetworkInfoProvider(app)
    private val scanner = SubnetScanner()
    private val _state = MutableStateFlow(DevicesState())
    val state: StateFlow<DevicesState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        scan()
    }

    fun scan() {
        job?.cancel()
        val info = provider.current()
        if (info == null) {
            _state.value = DevicesState()
            return
        }
        _state.value = DevicesState(info = info, scanning = true)
        job = viewModelScope.launch {
            scanner.scan(info).collect { d ->
                _state.update { it.copy(devices = it.devices + (d.octet to d)) }
            }
            _state.update { it.copy(scanning = false) }
        }
    }
}
