package io.github.dhans62.netra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dhans62.netra.domain.Device
import io.github.dhans62.netra.ui.theme.LocalPalette
import io.github.dhans62.netra.ui.theme.Palette
import kotlinx.coroutines.delay

@Composable
fun DevicesScreen(vm: DevicesViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val p = LocalPalette.current
    val clipboard = LocalClipboardManager.current
    val sys = WindowInsets.systemBars.asPaddingValues()
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1600)
            toast = null
        }
    }
    fun copy(text: String) {
        clipboard.setText(AnnotatedString(text))
        toast = "Disalin: $text"
    }

    val sorted = remember(s.devices) { s.devices.values.sortedBy { it.octet } }
    val info = s.info

    Box(Modifier.fillMaxSize().background(p.bg)) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = sys.calculateTopPadding() + 12.dp,
                bottom = sys.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(p.tag),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("N", color = p.tagInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("Netra", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        onClick = { vm.scan() },
                        enabled = !s.scanning,
                        shape = RoundedCornerShape(50),
                        color = p.ink,
                    ) {
                        Text(
                            if (s.scanning) "Memindai" else "Pindai",
                            color = p.onInk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                }
            }
            item {
                Column(Modifier.padding(top = 8.dp)) {
                    Text(
                        if (info != null) "Jaringan lokal" else "Tidak terhubung",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (info != null) info.ip.substringBeforeLast('.') + ".0/24"
                        else "Sambungkan ke Wi-Fi lalu tekan Pindai",
                        color = p.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                    )
                }
            }
            item { SubnetStrip(s.devices, p) }
            if (info != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoPill("IP kamu", info.ip, p, Modifier.weight(1f)) { copy(info.ip) }
                        val gw = info.gateway
                        if (gw != null) InfoPill("Gateway", gw, p, Modifier.weight(1f)) { copy(gw) }
                    }
                }
            }
            items(sorted, key = { it.octet }) { d ->
                DeviceRow(d, p) { copy(d.ip) }
            }
            if (info != null) {
                item {
                    Text(
                        "${sorted.size} perangkat merespons dari 254 alamat. " +
                            "Perangkat yang memblokir probe tidak akan muncul.",
                        color = p.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
        }

        toast?.let {
            Surface(
                shape = RoundedCornerShape(50),
                color = p.ink,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    it,
                    color = p.onInk,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun SubnetStrip(devices: Map<Int, Device>, p: Palette) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(32f / 8f)) {
        val cell = size.width / 32f
        for (i in 0 until 254) {
            val d = devices[i + 1]
            val color = when {
                d == null -> p.line
                d.isSelf -> p.ok
                d.hostname != null -> p.tag
                else -> p.ink
            }
            drawCircle(
                color = color,
                radius = cell * 0.38f,
                center = Offset((i % 32 + 0.5f) * cell, (i / 32 + 0.5f) * cell),
            )
        }
    }
}

@Composable
private fun InfoPill(label: String, value: String, p: Palette, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = p.surface, modifier = modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, color = p.muted, fontSize = 12.5.sp)
            Text(
                value,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DeviceRow(d: Device, p: Palette, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = p.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.tag)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ".${d.octet}",
                    color = p.tagInk,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (d.hostname != null) {
                    Text(
                        d.hostname,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text("Tanpa nama", color = p.muted, fontStyle = FontStyle.Italic)
                }
                val sub = buildString {
                    if (d.isSelf) append("Kamu \u00b7 ")
                    append(d.ip)
                    if (!d.isSelf) append(" \u00b7 ${d.latencyMs} ms")
                }
                Text(sub, color = p.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
