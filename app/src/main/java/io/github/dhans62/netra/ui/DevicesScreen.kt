package io.github.dhans62.netra.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import io.github.dhans62.netra.domain.Enrichment
import io.github.dhans62.netra.domain.Resolved
import io.github.dhans62.netra.domain.labelKeys
import io.github.dhans62.netra.domain.resolveName
import io.github.dhans62.netra.ui.theme.LocalPalette
import io.github.dhans62.netra.ui.theme.Palette
import kotlinx.coroutines.delay

data class RowData(
    val d: Device,
    val e: Enrichment?,
    val r: Resolved,
    val label: String?,
    val isGateway: Boolean = false,
) {
    val title: String? get() = label ?: r.name
}

private enum class Filter(val text: String) {
    All("Semua"), Named("Bernama"), NoName("Tanpa nama"), Labeled("Berlabel")
}

@Composable
fun DevicesScreen(vm: DevicesViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val p = LocalPalette.current
    val clipboard = LocalClipboardManager.current
    val sys = WindowInsets.systemBars.asPaddingValues()
    var toast by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf(Filter.All) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    var paused by rememberSaveable { mutableStateOf(false) }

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
    BackHandler(enabled = showMap) { showMap = false }
    LaunchedEffect(showMap, paused) {
        if (showMap && !paused) {
            while (true) {
                delay(15_000)
                if (!vm.state.value.scanning) vm.scan(keep = true)
            }
        }
    }

    val gw = s.info?.gateway
    val rows = remember(s.devices, s.enrich, s.labels, gw) {
        s.devices.values.sortedBy { it.octet }.map { d ->
            val e = s.enrich[d.ip]
            RowData(
                d, e, resolveName(d, e, gw),
                labelKeys(d, e).firstNotNullOfOrNull { s.labels[it] },
                d.ip == gw,
            )
        }
    }
    val shown = when (filter) {
        Filter.All -> rows
        Filter.Named -> rows.filter { it.title != null }
        Filter.NoName -> rows.filter { it.title == null }
        Filter.Labeled -> rows.filter { it.label != null }
    }
    fun count(f: Filter) = when (f) {
        Filter.All -> rows.size
        Filter.Named -> rows.count { it.title != null }
        Filter.NoName -> rows.count { it.title == null }
        Filter.Labeled -> rows.count { it.label != null }
    }
    val info = s.info
    val selRow = rows.firstOrNull { it.d.octet == s.selected }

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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PillButton("Peta", false, Modifier) { showMap = true }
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
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                            )
                        }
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
            item { SubnetStrip(s.devices, rows, p) }
            item { Legend(p) }
            if (info != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoPill("IP kamu", info.ip, p, Modifier.weight(1f)) { copy(info.ip) }
                        val gw = info.gateway
                        if (gw != null) InfoPill("Gateway", gw, p, Modifier.weight(1f)) { copy(gw) }
                    }
                }
            }
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Filter.values().forEach { f ->
                        FilterPill("${f.text} ${count(f)}", filter == f, p) { filter = f }
                    }
                }
            }
            items(shown, key = { it.d.octet }) { row ->
                DeviceRowItem(row, p, onOpen = { vm.select(row.d.octet) }, onCopy = { copy(row.d.ip) })
            }
            if (info != null) {
                item {
                    Text(
                        "${rows.size} perangkat terdeteksi dari 254 alamat. " +
                            "Perangkat yang memblokir probe tidak akan muncul.",
                        color = p.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                s.macStatus?.let { st ->
                    item {
                        Text(
                            "Pembacaan MAC: $st",
                            color = p.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }

        if (showMap) {
            MapScreen(
                rows = rows,
                gatewayIp = gw,
                scanning = s.scanning,
                lastUpdate = s.lastUpdate,
                paused = paused,
                onTogglePause = { paused = !paused },
                onBack = { showMap = false },
                onSelect = { vm.select(it) },
            )
        }

        if (selRow != null) {
            DeviceSheet(
                row = selRow,
                ports = s.ports,
                loading = s.portsLoading,
                onSave = { vm.saveLabel(selRow.d, it); toast = "Label disimpan" },
                onRescan = { vm.rescanPorts() },
                onCopy = { copy(it) },
                onDismiss = { vm.select(null) },
            )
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
private fun SubnetStrip(devices: Map<Int, Device>, rows: List<RowData>, p: Palette) {
    val named = remember(rows) { rows.filter { it.title != null }.map { it.d.octet }.toSet() }
    Canvas(Modifier.fillMaxWidth().aspectRatio(32f / 8f)) {
        val cell = size.width / 32f
        for (i in 0 until 254) {
            val d = devices[i + 1]
            val color = when {
                d == null -> p.line
                d.isSelf -> p.ok
                d.octet in named -> p.tag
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
private fun Legend(p: Palette) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            "Bernama" to p.tag,
            "Hanya IP" to p.ink,
            "HP ini" to p.ok,
            "Kosong" to p.line,
        ).forEach { (t, c) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c))
                Spacer(Modifier.width(6.dp))
                Text(t, color = p.muted, fontSize = 12.5.sp)
            }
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
private fun FilterPill(text: String, selected: Boolean, p: Palette, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) p.ink else Color.Transparent,
        border = if (selected) null else BorderStroke(1.5.dp, p.line),
    ) {
        Text(
            text,
            color = if (selected) p.onInk else p.ink,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun DeviceRowItem(row: RowData, p: Palette, onOpen: () -> Unit, onCopy: () -> Unit) {
    val d = row.d
    val title = row.title
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = p.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                if (title != null) {
                    Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("Tanpa nama", color = p.muted, fontStyle = FontStyle.Italic)
                }
                val sub = listOfNotNull(
                    if (row.isGateway && row.r.source != "Gateway") "Gateway" else null,
                    row.r.source,
                    row.e?.vendor,
                    if (!d.isSelf && d.latencyMs > 0) "${d.latencyMs} ms" else null,
                ).joinToString(" \u00b7 ").ifEmpty { "Hanya IP yang terdeteksi" }
                Text(sub, color = p.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CopyButton(p, onCopy)
        }
    }
}

@Composable
private fun CopyButton(p: Palette, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val w = size.width
            val st = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val side = Size(w * 0.56f, w * 0.56f)
            val r = CornerRadius(w * 0.14f)
            drawRoundRect(p.muted, Offset(w * 0.38f, w * 0.38f), side, r, style = st)
            drawRoundRect(p.muted, Offset(w * 0.06f, w * 0.06f), side, r, style = st)
        }
    }
}
