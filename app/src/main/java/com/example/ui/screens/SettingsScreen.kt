package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TasaRealRepository
import com.example.domain.Formatters
import com.example.domain.RateKey
import com.example.domain.SyncInterval
import com.example.domain.ThemeMode
import com.example.ui.MainUiState
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SettingsScreen(
  uiState: MainUiState,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetEcoMode: (Boolean) -> Unit,
  onSetWifiOnly: (Boolean) -> Unit,
  onSetSyncInterval: (SyncInterval) -> Unit,
  onSetDefaultRateKey: (RateKey) -> Unit,
  onSetDecimals: (Int) -> Unit,
  onSaveManualRate: (String) -> Boolean,
  onClearManualRate: () -> Unit,
  onSyncNow: () -> Unit,
  onClearHistoryCache: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val prefs = uiState.preferences
  var manualInput by remember(prefs.manualRate) {
    mutableStateOf(prefs.manualRate?.toString() ?: "")
  }
  var manualError by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("settings_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 4.dp),
      )
    }

    // Power & Data Optimization
    item {
      SettingsSectionCard(
        title = stringResource(R.string.settings_section_power),
        icon = Icons.Rounded.Bolt,
      ) {
        ToggleRow(
          title = stringResource(R.string.settings_eco_title),
          subtitle = stringResource(R.string.settings_eco_desc),
          checked = prefs.ecoMode,
          onCheckedChange = onSetEcoMode,
          testTag = "switch_eco_mode",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ToggleRow(
          title = stringResource(R.string.settings_wifi_title),
          subtitle = stringResource(R.string.settings_wifi_desc),
          checked = prefs.wifiOnlySync,
          onCheckedChange = onSetWifiOnly,
          testTag = "switch_wifi_only",
          leadingIcon = Icons.Rounded.Wifi,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.settings_interval_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SyncInterval.entries.forEach { interval ->
              FilterChip(
                selected = prefs.syncInterval == interval,
                onClick = { onSetSyncInterval(interval) },
                label = { Text(interval.labelEs) },
                modifier = Modifier.testTag("interval_chip_${interval.minutes}"),
              )
            }
          }
        }
      }
    }

    // Appearance (incl. OLED pure-black)
    item {
      SettingsSectionCard(
        title = stringResource(R.string.settings_theme_title),
        icon = Icons.Rounded.Palette,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val options = listOf(
            ThemeMode.SYSTEM to R.string.settings_theme_system,
            ThemeMode.LIGHT to R.string.settings_theme_light,
            ThemeMode.DARK to R.string.settings_theme_dark,
            ThemeMode.OLED to R.string.settings_theme_oled,
          )
          options.forEach { (mode, resId) ->
            FilterChip(
              selected = prefs.themeMode == mode,
              onClick = { onSetThemeMode(mode) },
              label = { Text(stringResource(resId)) },
              modifier = Modifier.testTag("theme_chip_${mode.storageValue}"),
            )
          }
        }
      }
    }

    // Display Preferences
    item {
      SettingsSectionCard(
        title = stringResource(R.string.settings_section_display),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.settings_default_rate_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              RateKey.USD_BCV,
              RateKey.USD_PARALLEL,
              RateKey.AVERAGE,
              RateKey.EUR_BCV,
            ).forEach { key ->
              FilterChip(
                selected = prefs.defaultRateKey == key,
                onClick = { onSetDefaultRateKey(key) },
                label = { Text(key.shortLabel) },
              )
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.settings_decimals_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 4).forEach { d ->
              FilterChip(
                selected = prefs.decimals == d,
                onClick = { onSetDecimals(d) },
                label = {
                  Text(
                    text = if (d == 2) "0,00" else "0,0000",
                    fontFamily = JetBrainsMonoFamily,
                  )
                },
              )
            }
          }
        }
      }
    }

    // Offline Manual Rate
    item {
      SettingsSectionCard(
        title = stringResource(R.string.settings_section_manual),
        icon = Icons.Rounded.Edit,
      ) {
        Text(
          text = stringResource(R.string.settings_manual_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = manualInput,
          onValueChange = {
            manualInput = it
            manualError = false
          },
          label = { Text("Bs. por 1 USD") },
          placeholder = { Text(stringResource(R.string.settings_manual_hint)) },
          isError = manualError,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("manual_rate_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              val ok = onSaveManualRate(manualInput)
              manualError = !ok
            },
            modifier = Modifier
              .weight(1f)
              .testTag("manual_rate_save_button"),
          ) {
            Text(stringResource(R.string.settings_manual_save))
          }
          if (prefs.manualRate != null) {
            OutlinedButton(
              onClick = {
                manualInput = ""
                onClearManualRate()
              },
              modifier = Modifier.testTag("manual_rate_clear_button"),
            ) {
              Text(stringResource(R.string.settings_manual_clear))
            }
          }
        }
      }
    }

    // Local Cache Diagnostics
    item {
      SettingsSectionCard(
        title = stringResource(R.string.settings_section_cache),
        icon = Icons.Rounded.Storage,
      ) {
        CacheStatRow(
          label = stringResource(R.string.settings_cache_rates),
          value = uiState.rates.size.toString(),
        )
        CacheStatRow(
          label = stringResource(R.string.settings_cache_history),
          value = uiState.historyAll.size.toString(),
        )
        CacheStatRow(
          label = stringResource(R.string.settings_cache_conversions),
          value = uiState.savedConversions.size.toString(),
        )
        CacheStatRow(
          label = stringResource(R.string.settings_cache_last_sync),
          value = Formatters.formatTimestamp(prefs.lastSyncMillis),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onSyncNow,
            enabled = !uiState.isSyncing,
            modifier = Modifier
              .weight(1f)
              .testTag("settings_sync_now_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_sync_now))
          }
          OutlinedButton(
            onClick = onClearHistoryCache,
            modifier = Modifier.testTag("settings_clear_cache_button"),
          ) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Limpiar")
          }
        }
      }
    }

    // Original Web App Portal
    item {
      SettingsSectionCard(
        title = stringResource(R.string.settings_section_web),
        icon = Icons.Rounded.Language,
      ) {
        Text(
          text = stringResource(R.string.settings_web_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TasaRealRepository.WEB_APP_URL))
            context.startActivity(intent)
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("open_web_app_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_open_web))
        }
        Text(
          text = stringResource(R.string.settings_attribution),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item { Spacer(modifier = Modifier.height(8.dp)) }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.shapes.large),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold,
        )
      }
      content()
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun CacheStatRow(
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.SemiBold,
    )
  }
}
