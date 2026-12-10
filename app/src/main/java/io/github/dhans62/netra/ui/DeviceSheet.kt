package io.github.dhans62.netra.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhans62.netra.domain.COMMON_PORTS
import io.github.dhans62.netra.domain.PORT_NAMES
import io.github.dhans62.netra.domain.isRandomMac
import io.github.dhans62.netra.domain.webUrl
import io.github.dhans62.netra.ui.theme.LocalPalette
import io.github.dhans62.netra.ui.theme.Palette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSheet(
    row: RowData,
    ports: List<Int>?,
    loading: Boolean,
    onSave: (String) -> Unit,
    onRescan: () -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val d = row.d
    val e = row.e
    val url = ports?.let { webUrl(d.ip, it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.bg,
        contentColor = p.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.tag)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        ".${d.octet}",
                        color = p.tagInk,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(row.title ?: "Tanpa nama", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(d.ip, color = p.muted, fontFamily = FontFamily.Monospace, fontSize = 13.5.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Salin IP", true, Modifier.weight(1f)) { onCopy(d.ip) }
                if (url != null) {
                    PillButton("Buka", false, Modifier.weight(1f)) {
                        try {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (ex: ActivityNotFoundException) {
                            // tidak ada browser
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            KvCard(
                listOf(
                    "Hostname" to (d.hostname ?: "Tidak ada"),
                    "Sumber nama" to (row.r.source ?: "Tidak ada yang menjawab"),
                    "Produsen dan model" to (e?.vendor ?: "Tidak diumumkan"),
                    "Layanan" to (e?.services?.joinToString(", ")?.ifBlank { null } ?: "Tidak ada"),
                    "Respons" to when {
                        d.isSelf -> "Perangkat ini"
                        d.latencyMs > 0 -> "${d.latencyMs} ms"
                        else -> "Hanya lewat discovery"
                    },
                    "MAC" to (e?.mac?.let { it + if (isRandomMac(it)) " (acak)" else "" } ?: "Tidak tersedia"),
                ),
                p,
            )

            SectionTitle("Label")
            var text by remember(row.label) { mutableStateOf(row.label ?: "") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Contoh: Kamera teras", color = p.muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = p.surface,
                        unfocusedContainerColor = p.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = p.ink,
                        focusedTextColor = p.ink,
                        unfocusedTextColor = p.ink,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                PillButton("Simpan", true, Modifier) { onSave(text) }
            }
            if (d.hostname == null && e?.mdnsName == null && e?.upnpName == null && e?.netbiosName == null) {
                Text(
                    "Perangkat ini tidak punya nama, jadi label bisa hilang kalau IP-nya berganti.",
                    color = p.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 8.dp),
                )
            }

            SectionTitle("Port terbuka")
            when {
                loading -> Text("Memindai port\u2026", color = p.muted, modifier = Modifier.padding(start = 6.dp))
                ports.isNullOrEmpty() -> Text(
                    "Tidak ada port terbuka dari ${COMMON_PORTS.size} yang dicek.",
                    color = p.muted,
                    modifier = Modifier.padding(start = 6.dp),
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ports.forEach { port ->
                        Surface(
                            onClick = { onCopy("${d.ip}:$port") },
                            shape = RoundedCornerShape(18.dp),
                            color = p.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row {
                                    Text(
                                        "$port",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(PORT_NAMES[port] ?: "Tidak dikenal")
                                }
                                Text("salin", color = p.muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            PillButton("Pindai ulang port", false, Modifier.fillMaxWidth()) { onRescan() }
        }
    }
}

@Composable
fun PillButton(text: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (filled) p.ink else Color.Transparent,
        border = if (filled) null else BorderStroke(1.5.dp, p.ink),
        modifier = modifier,
    ) {
        Text(
            text,
            color = if (filled) p.onInk else p.ink,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun KvCard(rows: List<Pair<String, String>>, p: Palette) {
    Surface(shape = RoundedCornerShape(22.dp), color = p.surface, modifier = Modifier.fillMaxWidth()) {
        Column {
            rows.forEachIndexed { i, (k, v) ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(k, color = p.muted)
                    Spacer(Modifier.width(12.dp))
                    Text(v, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
            }
        }
    }
}
