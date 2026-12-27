package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RatesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TasaRealTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels {
    val app = application as TasaRealApplication
    MainViewModel.Factory(app.container.repository)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      TasaRealTheme(
        themeMode = uiState.preferences.themeMode,
        ecoMode = uiState.preferences.ecoMode,
      ) {
        TasaRealApp(
          viewModel = viewModel,
        )
      }
    }
  }
}

private data class NavDestination(
  val tab: AppTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val Destinations = listOf(
  NavDestination(
    tab = AppTab.RATES,
    labelRes = R.string.nav_rates,
    selectedIcon = Icons.Rounded.CurrencyExchange,
    unselectedIcon = Icons.Outlined.CurrencyExchange,
  ),
  NavDestination(
    tab = AppTab.CALCULATOR,
    labelRes = R.string.nav_calculator,
    selectedIcon = Icons.Rounded.Calculate,
    unselectedIcon = Icons.Outlined.Calculate,
  ),
  NavDestination(
    tab = AppTab.HISTORY,
    labelRes = R.string.nav_history,
    selectedIcon = Icons.Rounded.History,
    unselectedIcon = Icons.Outlined.History,
  ),
  NavDestination(
    tab = AppTab.SETTINGS,
    labelRes = R.string.nav_settings,
    selectedIcon = Icons.Rounded.Tune,
    unselectedIcon = Icons.Outlined.Tune,
  ),
)

@Composable
private fun TasaRealApp(viewModel: MainViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(Unit) {
    viewModel.events.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  // Return to the Rates tab when pressing Back on secondary tabs
  BackHandler(enabled = uiState.activeTab != AppTab.RATES) {
    viewModel.selectTab(AppTab.RATES)
  }

  val showToast: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = if (uiState.preferences.ecoMode) 0.dp else 3.dp,
            windowInsets = WindowInsets.navigationBars,
          ) {
            Destinations.forEach { dest ->
              val selected = uiState.activeTab == dest.tab
              val label = stringResource(dest.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxHeight()
              .windowInsetsPadding(WindowInsets.navigationBars),
          ) {
            Destinations.forEach { dest ->
              val selected = uiState.activeTab == dest.tab
              val label = stringResource(dest.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          val contentModifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)

          when (uiState.activeTab) {
            AppTab.RATES -> RatesScreen(
              uiState = uiState,
              onRefresh = { viewModel.sync(force = true, forceHistory = false) },
              onDismissBanner = viewModel::dismissBanner,
              onUseRate = viewModel::openCalculatorWithRate,
              onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
              onCopied = showToast,
              modifier = contentModifier,
            )
            AppTab.CALCULATOR -> CalculatorScreen(
              uiState = uiState,
              onSelectRate = viewModel::selectCalcRate,
              onSwap = viewModel::swapCalcDirection,
              onKeyPress = viewModel::onKeypadPress,
              onQuickAmount = viewModel::setQuickAmount,
              onSaveConversion = viewModel::saveCurrentConversion,
              onMessage = showToast,
              modifier = contentModifier,
            )
            AppTab.HISTORY -> HistoryScreen(
              uiState = uiState,
              onSelectSubTab = viewModel::selectHistorySubTab,
              onSelectRange = viewModel::selectHistoryRange,
              onSyncHistory = { viewModel.sync(force = true, forceHistory = true) },
              onDeleteConversion = viewModel::deleteSavedConversion,
              onCopied = showToast,
              modifier = contentModifier,
            )
            AppTab.SETTINGS -> SettingsScreen(
              uiState = uiState,
              onSetThemeMode = viewModel::setThemeMode,
              onSetEcoMode = viewModel::setEcoMode,
              onSetWifiOnly = viewModel::setWifiOnly,
              onSetSyncInterval = viewModel::setSyncInterval,
              onSetDefaultRateKey = viewModel::setDefaultRateKey,
              onSetDecimals = viewModel::setDecimals,
              onSaveManualRate = viewModel::saveManualRate,
              onClearManualRate = viewModel::clearManualRate,
              onSyncNow = { viewModel.sync(force = true, forceHistory = true) },
              onClearHistoryCache = viewModel::clearHistoryCache,
              modifier = contentModifier,
            )
          }
        }
      }
    }
  }
}
