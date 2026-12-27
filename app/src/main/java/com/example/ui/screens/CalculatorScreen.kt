package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Formatters
import com.example.domain.RateKey
import com.example.ui.MainUiState
import com.example.ui.components.rateAccentColor
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun CalculatorScreen(
  uiState: MainUiState,
  onSelectRate: (RateKey) -> Unit,
  onSwap: () -> Unit,
  onKeyPress: (String) -> Unit,
  onQuickAmount: (String) -> Unit,
  onSaveConversion: () -> Unit,
  onMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val decimals = uiState.preferences.decimals
  val activeQuote = uiState.calculatorRateQuote
  val accent = activeQuote?.let { rateAccentColor(it.key) } ?: MaterialTheme.colorScheme.primary
  val result = uiState.calculatorResult
  val fromCode = uiState.calculatorFromCode
  val toCode = uiState.calculatorToCode

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = stringResource(R.string.calc_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (activeQuote != null) {
            "${activeQuote.displayName}: ${Formatters.formatRate(activeQuote.rate, decimals)}"
          } else {
            stringResource(R.string.calc_no_rate)
          },
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // Rate selector chips
    val selectableRates = uiState.rates.ifEmpty { emptyList() }
    if (selectableRates.isNotEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        selectableRates.forEach { quote ->
          val selected = activeQuote?.key == quote.key
          FilterChip(
            selected = selected,
            onClick = { onSelectRate(quote.key) },
            label = {
              Text(
                text = quote.key.shortLabel,
                style = MaterialTheme.typography.labelLarge,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = rateAccentColor(quote.key).copy(alpha = 0.16f),
              selectedLabelColor = rateAccentColor(quote.key),
            ),
            modifier = Modifier.testTag("calc_chip_${quote.key.storageKey}"),
          )
        }
      }
    }

    // Bidirectional conversion card
    Box(modifier = Modifier.fillMaxWidth()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Input pane
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.large),
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = stringResource(R.string.calc_from_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = if (fromCode == "VES") "Bolívares" else fromCode,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "${currencySymbol(fromCode)} ${uiState.calculator.rawInput}",
              style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("calc_input_display"),
            )
          }
        }

        // Result pane
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.45f), MaterialTheme.shapes.large),
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = stringResource(R.string.calc_result_label),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (toCode == "VES") "Bolívares" else toCode,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = if (result != null) {
                Formatters.formatCurrency(result, toCode, decimals)
              } else {
                "—"
              },
              style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
              color = accent,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("calc_result_display"),
            )
          }
        }
      }

      // Centered Swap button
      FilledTonalIconButton(
        onClick = onSwap,
        modifier = Modifier
          .align(Alignment.Center)
          .size(48.dp)
          .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
          .testTag("calc_swap_button"),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = accent,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Icon(
          imageVector = Icons.Rounded.SwapVert,
          contentDescription = stringResource(R.string.action_swap),
        )
      }
    }

    // Action row (Copy / Share / Save)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CalcActionPill(
        icon = Icons.Rounded.ContentCopy,
        label = stringResource(R.string.action_copy),
        enabled = result != null,
        onClick = {
          if (result != null) {
            val txt = Formatters.formatCurrency(result, toCode, decimals)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Tasa Real", txt))
            onMessage("Copiado: $txt")
          }
        },
        modifier = Modifier
          .weight(1f)
          .testTag("calc_copy_button"),
      )
      CalcActionPill(
        icon = Icons.Rounded.Share,
        label = stringResource(R.string.action_share),
        enabled = result != null && activeQuote != null,
        onClick = {
          if (result != null && activeQuote != null) {
            val shareText = buildString {
              appendLine("Cotización · Tasa Real")
              appendLine("${Formatters.formatCurrency(uiState.calculatorAmount, fromCode, 2)} = ${Formatters.formatCurrency(result, toCode, decimals)}")
              append("${activeQuote.displayName}: ${Formatters.formatRate(activeQuote.rate, decimals)}")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir cotización"))
          }
        },
        modifier = Modifier
          .weight(1f)
          .testTag("calc_share_button"),
      )
      CalcActionPill(
        icon = Icons.Rounded.BookmarkAdd,
        label = stringResource(R.string.action_save),
        enabled = result != null && uiState.calculatorAmount > 0.0,
        onClick = onSaveConversion,
        modifier = Modifier
          .weight(1f)
          .testTag("calc_save_button"),
      )
    }

    // Quick preset amounts
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf("1", "5", "10", "20", "50", "100", "500").forEach { preset ->
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(50))
            .clickable { onQuickAmount(preset) }
            .testTag("preset_$preset"),
          color = MaterialTheme.colorScheme.surface,
        ) {
          Box(
            modifier = Modifier
              .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${currencySymbol(fromCode)}$preset",
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // Multi-rate comparison strip (when converting foreign -> VES)
    if (uiState.rates.size > 1 && uiState.calculatorAmount > 0.0) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        uiState.rates.forEach { quote ->
          val converted = if (uiState.calculator.invertToBolivares) {
            uiState.calculatorAmount * quote.rate
          } else {
            uiState.calculatorAmount / quote.rate
          }
          val outCode = if (uiState.calculator.invertToBolivares) "VES" else quote.currencyCode
          Column(
            modifier = Modifier
              .clip(MaterialTheme.shapes.small)
              .background(MaterialTheme.colorScheme.surface)
              .border(
                1.dp,
                if (activeQuote?.key == quote.key) rateAccentColor(quote.key) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                MaterialTheme.shapes.small,
              )
              .clickable { onSelectRate(quote.key) }
              .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = quote.key.shortLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = Formatters.formatCurrency(converted, outCode, decimals),
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // Integrated tactile numeric keypad (no IME overhead, lower battery usage)
    NumericKeypad(onKeyPress = onKeyPress)

    Spacer(modifier = Modifier.height(6.dp))
  }
}

@Composable
private fun CalcActionPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor = if (enabled) {
    MaterialTheme.colorScheme.onSurface
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
  }

  Surface(
    modifier = modifier
      .height(48.dp)
      .clip(MaterialTheme.shapes.small)
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.shapes.small)
      .clickable(enabled = enabled, onClick = onClick),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun NumericKeypad(
  onKeyPress: (String) -> Unit,
) {
  val rows = listOf(
    listOf("7", "8", "9", "DEL"),
    listOf("4", "5", "6", "C"),
    listOf("1", "2", "3", "00"),
    listOf(",", "0"),
  )

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    rows.forEachIndexed { rowIndex, keys ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        keys.forEach { key ->
          val isSpecial = key == "DEL" || key == "C"
          val bg = when (key) {
            "C" -> MaterialTheme.colorScheme.secondaryContainer
            "DEL" -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surface
          }
          val fg = when (key) {
            "C" -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.onSurface
          }
          val weight = if (rowIndex == 3 && key == "0") 3f else 1f

          Surface(
            modifier = Modifier
              .weight(weight)
              .height(54.dp)
              .clip(MaterialTheme.shapes.medium)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = if (isSpecial) 0.35f else 0.55f),
                MaterialTheme.shapes.medium,
              )
              .clickable { onKeyPress(key) }
              .testTag("keypad_$key"),
            color = bg,
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (key == "DEL") {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Backspace,
                  contentDescription = stringResource(R.string.calc_backspace_desc),
                  tint = fg,
                  modifier = Modifier.size(22.dp),
                )
              } else {
                Text(
                  text = key,
                  style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                  color = fg,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun currencySymbol(code: String): String = when (code.uppercase()) {
  "VES", "BS" -> "Bs."
  "EUR" -> "€"
  else -> "$"
}
