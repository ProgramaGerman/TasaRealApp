package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.NetworkStatus
import com.example.domain.RateKey
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun rateAccentColor(key: RateKey): Color = when (key) {
  RateKey.USD_BCV -> MaterialTheme.colorScheme.primary
  RateKey.USD_PARALLEL -> MaterialTheme.colorScheme.secondary
  RateKey.EUR_BCV, RateKey.EUR_PARALLEL -> MaterialTheme.colorScheme.tertiary
  RateKey.AVERAGE -> MaterialTheme.colorScheme.primary
  RateKey.MANUAL -> MaterialTheme.colorScheme.onSurface
}

@Composable
fun rateContainerColor(key: RateKey): Color = when (key) {
  RateKey.USD_BCV, RateKey.AVERAGE -> MaterialTheme.colorScheme.primaryContainer
  RateKey.USD_PARALLEL -> MaterialTheme.colorScheme.secondaryContainer
  RateKey.EUR_BCV, RateKey.EUR_PARALLEL -> MaterialTheme.colorScheme.tertiaryContainer
  RateKey.MANUAL -> MaterialTheme.colorScheme.surfaceContainerHigh
}

@Composable
fun StatusPill(
  networkStatus: NetworkStatus,
  isSyncing: Boolean,
  ecoMode: Boolean,
  modifier: Modifier = Modifier,
) {
  val (label, icon, tint, bg) = when {
    isSyncing -> StatusStyle(
      "Sincronizando…",
      Icons.Rounded.Sync,
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.primaryContainer,
    )
    !networkStatus.isOnline -> StatusStyle(
      "Caché offline",
      Icons.Rounded.CloudOff,
      MaterialTheme.colorScheme.secondary,
      MaterialTheme.colorScheme.secondaryContainer,
    )
    ecoMode -> StatusStyle(
      "Modo Eco",
      Icons.Rounded.Bolt,
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.primaryContainer,
    )
    else -> StatusStyle(
      "En línea",
      Icons.Rounded.CloudDone,
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.primaryContainer,
    )
  }

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bg)
      .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(50))
      .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(13.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = tint,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

private data class StatusStyle(
  val label: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val tint: Color,
  val background: Color,
)

@Composable
fun RateDeltaBadge(
  deltaPercent: Double,
  modifier: Modifier = Modifier,
) {
  val isUp = deltaPercent >= 0.0
  val tint = if (isUp) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
  val bg = tint.copy(alpha = 0.14f)

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(bg)
      .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
      contentDescription = if (isUp) "Subida" else "Bajada",
      tint = tint,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = Formatters.formatDelta(deltaPercent),
      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
      color = tint,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun BrandMark(modifier: Modifier = Modifier) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  Box(
    modifier = modifier
      .size(34.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(MaterialTheme.colorScheme.primaryContainer)
      .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(20.dp)) {
      val w = size.width
      val h = size.height
      drawCircle(
        color = secondary,
        radius = w * 0.42f,
        center = Offset(w * 0.5f, h * 0.5f),
        style = Stroke(width = w * 0.1f, cap = StrokeCap.Round),
      )
      val path = Path().apply {
        moveTo(w * 0.16f, h * 0.78f)
        lineTo(w * 0.44f, h * 0.48f)
        lineTo(w * 0.58f, h * 0.62f)
        lineTo(w * 0.86f, h * 0.24f)
      }
      drawPath(
        path = path,
        color = primary,
        style = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }
  }
}

@Composable
fun MiniSparkline(
  values: List<Double>,
  lineColor: Color,
  modifier: Modifier = Modifier,
) {
  if (values.size < 2) return
  Canvas(modifier = modifier) {
    val minVal = values.minOrNull() ?: return@Canvas
    val maxVal = values.maxOrNull() ?: return@Canvas
    val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
    val stepX = size.width / (values.size - 1).coerceAtLeast(1)
    val padY = size.height * 0.12f
    val drawH = size.height - padY * 2f

    val linePath = Path()
    val fillPath = Path()
    values.forEachIndexed { idx, v ->
      val x = idx * stepX
      val y = padY + drawH * (1f - ((v - minVal) / range).toFloat())
      if (idx == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
      if (idx == values.lastIndex) {
        fillPath.lineTo(x, size.height)
        fillPath.close()
      }
    }

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
      ),
    )
    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    val lastY = padY + drawH * (1f - ((values.last() - minVal) / range).toFloat())
    drawCircle(
      color = lineColor,
      radius = 3.5.dp.toPx(),
      center = Offset(size.width, lastY),
    )
  }
}

@Composable
fun CurrencyBadge(
  label: String,
  accent: Color,
  container: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(40.dp)
      .clip(CircleShape)
      .background(container),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
      color = accent,
      fontWeight = FontWeight.Bold,
    )
  }
}
