package io.github.dhans62.netra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhans62.netra.ui.theme.LocalPalette
import io.github.dhans62.netra.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Peta radial: gateway di tengah, perangkat lain di sekelilingnya. Ini bukan topologi
 * sebenarnya (Android tidak bisa mengetahuinya), melainkan tampilan hub-and-spoke.
 * Posisi ditentukan dari angka terakhir IP supaya tidak berpindah saat ada perangkat baru.
 */
@Composable
fun MapScreen(
    rows: List<RowData>,
    gatewayIp: String?,
    scanning: Boolean,
    lastUpdate: Long,
    paused: Boolean,
    onTogglePause: () -> Unit,
    onBack: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val p = LocalPalette.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val status = "${rows.size} online \u00b7 " + when {
        scanning -> "memindai\u2026"
        paused -> "dijeda"
        lastUpdate == 0L -> "belum ada data"
        else -> "diperbarui ${((now - lastUpdate) / 1000).coerceAtLeast(0)} dtk lalu"
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(onClick = onBack, shape = CircleShape, color = p.surface, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("\u2039", fontSize = 28.sp) }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Peta jaringan langsung",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            PillButton(if (paused) "Lanjut" else "Jeda", false, Modifier, onTogglePause)
        }
        Text(
            status,
            color = p.muted,
            modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 12.dp),
        )

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(p.surface),
        ) {
            val density = LocalDensity.current
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }
            val cx = wPx / 2f
            val cy = hPx / 2f
            val margin = with(density) { 56.dp.toPx() }
            val maxR = min(wPx, hPx) / 2f - margin

            val gateway = rows.firstOrNull { it.isGateway }
            val others = rows.filter { !it.isGateway }
            val pos = others.associate { it.d.octet to nodePos(it.d.octet, cx, cy, maxR) }

            Canvas(Modifier.fillMaxSize()) {
                pos.values.forEach { drawLine(p.line, Offset(cx, cy), it, strokeWidth = 2.dp.toPx()) }
            }

            MapNode(
                x = cx, y = cy, size = 58.dp,
                text = gateway?.d?.octet?.toString() ?: gatewayIp?.substringAfterLast('.') ?: "?",
                label = "Gateway", ring = p.ok, p = p,
                onClick = gateway?.let { g -> { onSelect(g.d.octet) } },
            )
            others.forEach { row ->
                val o = pos.getValue(row.d.octet)
                val ring = when {
                    row.d.isSelf -> p.tag
                    row.title != null -> p.ink
                    else -> p.muted
                }
                MapNode(
                    x = o.x, y = o.y, size = 46.dp,
                    text = row.d.octet.toString(),
                    label = if (row.d.isSelf) "Perangkat ini" else row.title,
                    ring = ring, p = p,
                    onClick = { onSelect(row.d.octet) },
                )
            }
            if (rows.isEmpty()) {
                Text(
                    "Belum ada perangkat",
                    color = p.muted,
                    modifier = Modifier.align(Alignment.Center).padding(top = 80.dp),
                )
            }
        }
    }
}

private fun nodePos(octet: Int, cx: Float, cy: Float, maxR: Float): Offset {
    val angle = octet * 2.3999632f
    val frac = 0.45f + 0.55f * (((octet * 37) % 100) / 100f)
    return Offset(cx + cos(angle) * maxR * frac, cy + sin(angle) * maxR * frac)
}

@Composable
private fun MapNode(
    x: Float,
    y: Float,
    size: Dp,
    text: String,
    label: String?,
    ring: Color,
    p: Palette,
    onClick: (() -> Unit)?,
) {
    val density = LocalDensity.current
    val halfW = with(density) { 48.dp.toPx() }
    val r = with(density) { size.toPx() / 2f }
    Column(
        Modifier
            .width(96.dp)
            .offset { IntOffset((x - halfW).roundToInt(), (y - r).roundToInt()) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = { onClick?.invoke() },
            enabled = onClick != null,
            shape = CircleShape,
            color = p.bg,
            border = BorderStroke(3.dp, ring),
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        if (label != null) {
            Text(
                label,
                color = p.muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
