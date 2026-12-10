package io.github.dhans62.netra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhans62.netra.domain.DeviceType

@Composable
fun DeviceIcon(type: DeviceType, color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    if (type == DeviceType.Unknown) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("?", color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        return
    }
    Canvas(modifier) {
        val u = size.width / 24f
        val sw = 1.9f * u
        val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) =
            drawRoundRect(color, Offset(l * u, t * u), Size((r - l) * u, (b - t) * u), CornerRadius(rad * u), style = st)
        fun ln(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), strokeWidth = sw, cap = StrokeCap.Round)
        fun dot(x: Float, y: Float, r: Float) = drawCircle(color, r * u, Offset(x * u, y * u))

        when (type) {
            DeviceType.Router -> {
                rr(3f, 14f, 21f, 20f, 2.5f)
                dot(7.5f, 17f, 1f)
                dot(11f, 17f, 1f)
                drawArc(color, 225f, 90f, false, Offset(9f * u, 9f * u), Size(6f * u, 6f * u), style = st)
                drawArc(color, 225f, 90f, false, Offset(6f * u, 6f * u), Size(12f * u, 12f * u), style = st)
            }
            DeviceType.Computer -> {
                rr(3f, 4f, 21f, 16f, 2f)
                ln(12f, 16f, 12f, 20f)
                ln(8f, 20f, 16f, 20f)
            }
            DeviceType.Tv -> {
                rr(3f, 5f, 21f, 17f, 2f)
                ln(8f, 20f, 16f, 20f)
                val play = Path().apply {
                    moveTo(10.5f * u, 8.5f * u)
                    lineTo(14.5f * u, 11f * u)
                    lineTo(10.5f * u, 13.5f * u)
                    close()
                }
                drawPath(play, color)
            }
            DeviceType.Phone -> {
                rr(7f, 2.5f, 17f, 21.5f, 2.5f)
                ln(10.5f, 18.5f, 13.5f, 18.5f)
            }
            DeviceType.Printer -> {
                rr(3f, 9f, 21f, 18f, 2.5f)
                rr(7f, 3f, 17f, 9f, 1f)
                rr(7f, 14f, 17f, 21f, 1f)
            }
            DeviceType.Server -> {
                rr(4f, 4f, 20f, 10f, 2f)
                rr(4f, 14f, 20f, 20f, 2f)
                dot(8f, 7f, 1f)
                dot(8f, 17f, 1f)
            }
            DeviceType.Unknown -> Unit
        }
    }
}
