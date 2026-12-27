package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Formatters
import com.example.domain.RateKey
import com.example.domain.RateQuote
import com.example.ui.MainUiState
import com.example.ui.SpreadInfo
import com.example.ui.components.BrandMark
import com.example.ui.components.CurrencyBadge
import com.example.ui.components.MiniSparkline
import com.example.ui.components.RateDeltaBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.rateAccentColor
import com.example.ui.components.rateContainerColor
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatesScreen(
  uiState: MainUiState,
  onRefresh: () -> Unit,
  onDismissBanner: () -> Unit,
  onUseRate: (RateKey) -> Unit,
  onOpenSettings: () -> Unit,
  onCopied: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val primaryRate = uiState.primaryRate
  val otherRates = uiState.rates.filter { it.key != primaryRate?.key }
  val sparklineSeries = uiState.filteredHistory(
    when (primaryRate?.key) {
      RateKey.USD_PARALLEL -> RateKey.USD_PARALLEL.storageKey
      else -> RateKey.USD_BCV.storageKey
    },
  ).takeLast(14).map { it.rate }

  PullToRefreshBox(
    isRefreshing = uiState.isSyncing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("rates_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        RatesHeader(
          uiState = uiState,
          onRefresh = onRefresh,
        )
      }

      if (uiState.syncBannerMessage != null) {
        item {
          OfflineInfoBanner(
            message = uiState.syncBannerMessage,
            onDismiss = onDismissBanner,
          )
        }
      }

      if (primaryRate == null) {
        item {
          EmptyRatesState(
            isSyncing = uiState.isSyncing,
            onRetry = onRefresh,
            onSetManual = onOpenSettings,
          )
        }
      } else {
        item {
          HeroRateCard(
            quote = primaryRate,
            decimals = uiState.preferences.decimals,
            sparklineValues = sparklineSeries,
            isOffline = !uiState.networkStatus.isOnline,
            ecoMode = uiState.preferences.ecoMode,
            onCopy = {
              val formatted = Formatters.formatRate(primaryRate.rate, uiState.preferences.decimals)
              copyToClipboard(context, primaryRate.displayName, formatted)
              onCopied("Copiado: $formatted")
            },
            onCalculate = { onUseRate(primaryRate.key) },
          )
        }

        uiState.spread?.let { spread ->
          item {
            SpreadComparisonCard(
              spread = spread,
              decimals = uiState.preferences.decimals,
            )
          }
        }

        if (otherRates.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.rates_all_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = Formatters.formatRelativeTime(uiState.preferences.lastSyncMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          items(otherRates, key = { it.key.storageKey }) { quote ->
            RateRowCard(
              quote = quote,
              decimals = uiState.preferences.decimals,
              onClick = { onUseRate(quote.key) },
              onCopy = {
                val formatted = Formatters.formatRate(quote.rate, uiState.preferences.decimals)
                copyToClipboard(context, quote.displayName, formatted)
                onCopied("Copiado: $formatted")
              },
            )
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun RatesHeader(
  uiState: MainUiState,
  onRefresh: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp, bottom = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      BrandMark()
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (uiState.preferences.lastSyncMillis > 0L) {
            "Actualizado ${Formatters.formatRelativeTime(uiState.preferences.lastSyncMillis)}"
          } else {
            stringResource(R.string.app_subtitle)
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      StatusPill(
        networkStatus = uiState.networkStatus,
        isSyncing = uiState.isSyncing,
        ecoMode = uiState.preferences.ecoMode,
      )
      IconButton(
        onClick = onRefresh,
        enabled = !uiState.isSyncing,
        modifier = Modifier.testTag("refresh_rates_button"),
      ) {
        if (uiState.isSyncing) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.action_refresh),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun OfflineInfoBanner(
  message: String,
  onDismiss: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .background(MaterialTheme.colorScheme.secondaryContainer)
      .border(
        1.dp,
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
        MaterialTheme.shapes.medium,
      )
      .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Rounded.CloudOff,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.weight(1f),
    )
    IconButton(onClick = onDismiss) {
      Icon(
        imageVector = Icons.Rounded.Close,
        contentDescription = "Cerrar aviso",
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun HeroRateCard(
  quote: RateQuote,
  decimals: Int,
  sparklineValues: List<Double>,
  isOffline: Boolean,
  ecoMode: Boolean,
  onCopy: () -> Unit,
  onCalculate: () -> Unit,
) {
  val accent = rateAccentColor(quote.key)
  val borderBrush = if (ecoMode) {
    Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.25f)))
  } else {
    Brush.linearGradient(
      listOf(accent.copy(alpha = 0.5f), MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    )
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .border(1.dp, borderBrush, MaterialTheme.shapes.large)
      .testTag("hero_rate_card"),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = if (ecoMode) 0.dp else 2.dp,
  ) {
    Box(
      modifier = Modifier.background(
        if (ecoMode) {
          Brush.verticalGradient(
            listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface),
          )
        } else {
          Brush.linearGradient(
            listOf(
              accent.copy(alpha = 0.08f),
              MaterialTheme.colorScheme.surface,
            ),
          )
        },
      ),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.rates_primary_label).uppercase(),
              style = MaterialTheme.typography.labelMedium,
              color = accent,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${quote.displayName} · ${quote.sourceLabel}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          quote.deltaPercent?.let { delta ->
            RateDeltaBadge(deltaPercent = delta)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
              Text(
                text = "Bs.",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp, end = 6.dp),
              )
              Text(
                text = Formatters.formatAmount(quote.rate, decimals),
                style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "1 ${quote.currencyCode} = ${Formatters.formatRate(quote.rate, decimals)}" +
                if (isOffline) " · guardado" else "",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (sparklineValues.size >= 2) {
            MiniSparkline(
              values = sparklineValues,
              lineColor = accent,
              modifier = Modifier
                .width(96.dp)
                .height(48.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onCalculate,
            modifier = Modifier
              .weight(1f)
              .testTag("hero_calculate_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = accent,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            shape = MaterialTheme.shapes.small,
          ) {
            Icon(
              imageVector = Icons.Rounded.Calculate,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_use_rate))
          }

          FilledTonalButton(
            onClick = onCopy,
            modifier = Modifier.testTag("hero_copy_button"),
            shape = MaterialTheme.shapes.small,
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_copy))
          }
        }
      }
    }
  }
}

@Composable
private fun SpreadComparisonCard(
  spread: SpreadInfo,
  decimals: Int,
) {
  val ratio = if (spread.parallelRate > 0.0) {
    (spread.officialRate / spread.parallelRate).toFloat().coerceIn(0.1f, 1f)
  } else 1f
  val spreadPositive = spread.differenceBs >= 0.0
  val spreadColor = if (spreadPositive) {
    MaterialTheme.colorScheme.secondary
  } else {
    MaterialTheme.colorScheme.primary
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = null,
            tint = spreadColor,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.rates_spread_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = Formatters.formatDelta(spread.percentSpread),
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
          color = spreadColor,
          fontWeight = FontWeight.Bold,
        )
      }

      // Proportional bar comparing BCV vs Parallel
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(MaterialTheme.colorScheme.secondaryContainer),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(ratio)
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Diferencia",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = Formatters.formatRate(spread.differenceBs, decimals),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = stringResource(R.string.rates_average_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = Formatters.formatRate(spread.averageRate, decimals),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun RateRowCard(
  quote: RateQuote,
  decimals: Int,
  onClick: () -> Unit,
  onCopy: () -> Unit,
) {
  val accent = rateAccentColor(quote.key)
  val container = rateContainerColor(quote.key)
  val badgeText = when (quote.key) {
    RateKey.USD_BCV -> "BCV"
    RateKey.USD_PARALLEL -> "P2P"
    RateKey.AVERAGE -> "AVG"
    RateKey.EUR_BCV, RateKey.EUR_PARALLEL -> "EUR"
    RateKey.MANUAL -> "MAN"
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .testTag("rate_card_${quote.key.storageKey}"),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CurrencyBadge(
        label = badgeText,
        accent = accent,
        container = container,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = quote.displayName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = quote.sourceLabel,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = Formatters.formatRate(quote.rate, decimals),
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
        )
        quote.deltaPercent?.let { delta ->
          Text(
            text = Formatters.formatDelta(delta),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (delta >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
          )
        }
      }
      IconButton(
        onClick = onCopy,
        modifier = Modifier.testTag("copy_rate_${quote.key.storageKey}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ContentCopy,
          contentDescription = "Copiar ${quote.displayName}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun EmptyRatesState(
  isSyncing: Boolean,
  onRetry: () -> Unit,
  onSetManual: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 24.dp)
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
        imageVector = Icons.Rounded.CloudOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = stringResource(R.string.rates_empty_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.rates_empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Button(
        onClick = onRetry,
        enabled = !isSyncing,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("empty_retry_sync_button"),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.action_retry))
      }
      OutlinedButton(
        onClick = onSetManual,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("empty_manual_rate_button"),
      ) {
        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.action_set_manual_rate))
      }
    }
  }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
