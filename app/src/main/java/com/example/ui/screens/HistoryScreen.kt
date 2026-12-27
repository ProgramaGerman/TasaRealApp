package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Formatters
import com.example.domain.HistoryPoint
import com.example.domain.HistoryRange
import com.example.domain.RateKey
import com.example.domain.SavedConversion
import com.example.ui.HistoryStats
import com.example.ui.MainUiState
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
  uiState: MainUiState,
  onSelectSubTab: (Int) -> Unit,
  onSelectRange: (HistoryRange) -> Unit,
  onSyncHistory: () -> Unit,
  onDeleteConversion: (Long) -> Unit,
  onCopied: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val officialSeries = remember(uiState.historyAll, uiState.historyRange) {
    uiState.filteredHistory(RateKey.USD_BCV.storageKey)
  }
  val parallelSeries = remember(uiState.historyAll, uiState.historyRange) {
    uiState.filteredHistory(RateKey.USD_PARALLEL.storageKey)
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("history_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.history_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(
          onClick = onSyncHistory,
          enabled = !uiState.isSyncing,
          modifier = Modifier.testTag("history_sync_button"),
        ) {
          if (uiState.isSyncing) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.action_sync_history),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        val tabs = listOf(
          stringResource(R.string.history_tab_chart),
          "${stringResource(R.string.history_tab_saved)} (${uiState.savedConversions.size})",
        )
        tabs.forEachIndexed { index, label ->
          SegmentedButton(
            selected = uiState.historySubTab == index,
            onClick = { onSelectSubTab(index) },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
            modifier = Modifier.testTag("history_tab_$index"),
          ) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    if (uiState.historySubTab == 0) {
      if (uiState.preferences.ecoMode && officialSeries.isEmpty()) {
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.medium)
              .background(MaterialTheme.colorScheme.primaryContainer)
              .clickable(onClick = onSyncHistory)
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.history_eco_skipped),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      if (officialSeries.size < 2 && parallelSeries.size < 2) {
        item {
          EmptyHistoryChartCard(
            isSyncing = uiState.isSyncing,
            onSync = onSyncHistory,
          )
        }
      } else {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            HistoryRange.entries.forEach { range ->
              FilterChip(
                selected = uiState.historyRange == range,
                onClick = { onSelectRange(range) },
                label = {
                  Text(
                    text = range.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                  )
                },
                modifier = Modifier.testTag("history_range_${range.label}"),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (uiState.preferences.lastHistorySyncMillis > 0L) {
              Text(
                text = Formatters.formatRelativeTime(uiState.preferences.lastHistorySyncMillis),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        item {
          TrendChartCard(
            officialSeries = officialSeries,
            parallelSeries = parallelSeries,
            decimals = uiState.preferences.decimals,
          )
        }

        uiState.historyStats?.let { stats ->
          item {
            StatsGrid(
              stats = stats,
              decimals = uiState.preferences.decimals,
            )
          }
        }
      }
    } else {
      if (uiState.savedConversions.isEmpty()) {
        item {
          EmptySavedConversionsCard()
        }
      } else {
        items(uiState.savedConversions, key = { it.id }) { item ->
          SavedConversionRow(
            conversion = item,
            decimals = uiState.preferences.decimals,
            onCopy = {
              val text = "${Formatters.formatCurrency(item.amountInput, item.fromCurrency, 2)} = " +
                Formatters.formatCurrency(item.resultAmount, item.toCurrency, uiState.preferences.decimals)
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              clipboard.setPrimaryClip(ClipData.newPlainText("Tasa Real", text))
              onCopied("Copiado: $text")
            },
            onDelete = { onDeleteConversion(item.id) },
          )
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun TrendChartCard(
  officialSeries: List<HistoryPoint>,
  parallelSeries: List<HistoryPoint>,
  decimals: Int,
) {
  val officialColor = MaterialTheme.colorScheme.primary
  val parallelColor = MaterialTheme.colorScheme.secondary
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  val dates = remember(officialSeries, parallelSeries) {
    (officialSeries.map { it.dateIso } + parallelSeries.map { it.dateIso })
      .distinct()
      .sorted()
  }
  val officialMap = remember(officialSeries) { officialSeries.associate { it.dateIso to it.rate } }
  val parallelMap = remember(parallelSeries) { parallelSeries.associate { it.dateIso to it.rate } }

  var selectedIndex by remember(dates) { mutableStateOf<Int?>(null) }

  val inspectedIdx = (selectedIndex ?: dates.lastIndex).coerceIn(0, (dates.size - 1).coerceAtLeast(0))
  val inspectedDate = dates.getOrNull(inspectedIdx)
  val inspectedOff = inspectedDate?.let { officialMap[it] }
  val inspectedPar = inspectedDate?.let { parallelMap[it] }

  val allValues = remember(officialSeries, parallelSeries) {
    (officialSeries.map { it.rate } + parallelSeries.map { it.rate }).filter { it > 0.0 }
  }
  val minVal = allValues.minOrNull() ?: 0.0
  val maxVal = allValues.maxOrNull() ?: 1.0
  val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.large),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Inspected point readout
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = inspectedDate?.let { Formatters.formatIsoDateShort(it) } ?: "—",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = if (selectedIndex != null) "Punto seleccionado" else "Último registro",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          if (inspectedOff != null) {
            LegendReadout(
              dotColor = officialColor,
              label = stringResource(R.string.history_legend_official),
              value = Formatters.formatRate(inspectedOff, decimals),
            )
          }
          if (inspectedPar != null) {
            LegendReadout(
              dotColor = parallelColor,
              label = stringResource(R.string.history_legend_parallel),
              value = Formatters.formatRate(inspectedPar, decimals),
            )
          }
        }
      }

      // Interactive multi-series Canvas
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .pointerInput(dates) {
            detectTapGestures { offset ->
              if (dates.size > 1) {
                val idx = ((offset.x / size.width) * (dates.size - 1)).roundToInt()
                  .coerceIn(0, dates.lastIndex)
                selectedIndex = idx
              }
            }
          }
          .pointerInput(dates) {
            detectHorizontalDragGestures(
              onHorizontalDrag = { change, _ ->
                if (dates.size > 1) {
                  val idx = ((change.position.x / size.width) * (dates.size - 1)).roundToInt()
                    .coerceIn(0, dates.lastIndex)
                  selectedIndex = idx
                }
              },
            )
          },
      ) {
        val padTop = 10.dp.toPx()
        val padBottom = 10.dp.toPx()
        val drawH = size.height - padTop - padBottom
        val stepX = if (dates.size > 1) size.width / (dates.size - 1) else size.width

        // Subtle horizontal reference grid lines
        repeat(4) { i ->
          val y = padTop + (drawH / 3f) * i
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
          )
        }

        fun drawSeries(map: Map<String, Double>, color: Color) {
          val path = Path()
          var started = false
          dates.forEachIndexed { idx, date ->
            val v = map[date] ?: return@forEachIndexed
            val x = idx * stepX
            val y = padTop + drawH * (1f - ((v - minVal) / span).toFloat())
            if (!started) {
              path.moveTo(x, y)
              started = true
            } else {
              path.lineTo(x, y)
            }
          }
          if (started) {
            drawPath(
              path = path,
              color = color,
              style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }
        }

        drawSeries(parallelMap, parallelColor)
        drawSeries(officialMap, officialColor)

        // Vertical scrubbing crosshair
        if (dates.size > 1) {
          val x = inspectedIdx * stepX
          drawLine(
            color = gridColor.copy(alpha = 0.9f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1.5.dp.toPx(),
          )
          inspectedOff?.let { v ->
            val y = padTop + drawH * (1f - ((v - minVal) / span).toFloat())
            drawCircle(color = officialColor, radius = 5.dp.toPx(), center = Offset(x, y))
          }
          inspectedPar?.let { v ->
            val y = padTop + drawH * (1f - ((v - minVal) / span).toFloat())
            drawCircle(color = parallelColor, radius = 5.dp.toPx(), center = Offset(x, y))
          }
        }
      }

      if (dates.size >= 2) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = Formatters.formatIsoDateShort(dates.first()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Arrastra para inspeccionar",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = Formatters.formatIsoDateShort(dates.last()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun LegendReadout(
  dotColor: Color,
  label: String,
  value: String,
) {
  Column(horizontalAlignment = Alignment.End) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(dotColor),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun StatsGrid(
  stats: HistoryStats,
  decimals: Int,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      MetricTile(
        label = stringResource(R.string.history_stat_min),
        value = Formatters.formatRate(stats.minRate, decimals),
        accent = MaterialTheme.colorScheme.primary,
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = stringResource(R.string.history_stat_max),
        value = Formatters.formatRate(stats.maxRate, decimals),
        accent = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.weight(1f),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      MetricTile(
        label = stringResource(R.string.history_stat_change),
        value = Formatters.formatDelta(stats.changePercent),
        accent = if (stats.changePercent >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = stringResource(R.string.history_stat_avg_spread),
        value = stats.averageSpreadPercent?.let { Formatters.formatDelta(it) } ?: "—",
        accent = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun SavedConversionRow(
  conversion: SavedConversion,
  decimals: Int,
  onCopy: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "${Formatters.formatCurrency(conversion.amountInput, conversion.fromCurrency, 2)} → ${
            Formatters.formatCurrency(conversion.resultAmount, conversion.toCurrency, decimals)
          }",
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${conversion.rateLabel} · ${Formatters.formatRate(conversion.rateUsed, decimals)} · ${
            Formatters.formatRelativeTime(conversion.createdAtMillis)
          }",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onCopy) {
        Icon(
          imageVector = Icons.Rounded.ContentCopy,
          contentDescription = stringResource(R.string.action_copy),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.action_delete),
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun EmptyHistoryChartCard(
  isSyncing: Boolean,
  onSync: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.large),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = stringResource(R.string.history_empty_chart_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.history_empty_chart_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = onSync,
        enabled = !isSyncing,
        modifier = Modifier.testTag("empty_sync_history_button"),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.action_sync_history))
      }
    }
  }
}

@Composable
private fun EmptySavedConversionsCard() {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.large),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.BookmarkBorder,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(42.dp),
      )
      Text(
        text = stringResource(R.string.history_empty_saved_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.history_empty_saved_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
