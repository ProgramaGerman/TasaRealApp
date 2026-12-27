package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TasaRealRepository
import com.example.domain.AppPreferences
import com.example.domain.AppTab
import com.example.domain.Formatters
import com.example.domain.HistoryPoint
import com.example.domain.HistoryRange
import com.example.domain.NetworkStatus
import com.example.domain.RateKey
import com.example.domain.RateQuote
import com.example.domain.SavedConversion
import com.example.domain.SyncInterval
import com.example.domain.SyncResult
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

data class SpreadInfo(
  val officialRate: Double,
  val parallelRate: Double,
  val differenceBs: Double,
  val percentSpread: Double,
  val averageRate: Double,
)

data class HistoryStats(
  val minRate: Double,
  val maxRate: Double,
  val changePercent: Double,
  val averageSpreadPercent: Double?,
)

data class CalculatorState(
  val selectedRateKey: RateKey = RateKey.USD_BCV,
  val rawInput: String = "100",
  val invertToBolivares: Boolean = true, // true: USD/EUR -> VES, false: VES -> USD/EUR
)

data class MainUiState(
  val activeTab: AppTab = AppTab.RATES,
  val preferences: AppPreferences = AppPreferences(),
  val networkStatus: NetworkStatus = NetworkStatus(),
  val isSyncing: Boolean = false,
  val syncBannerMessage: String? = null,
  val rates: List<RateQuote> = emptyList(),
  val spread: SpreadInfo? = null,
  val historyAll: List<HistoryPoint> = emptyList(),
  val historyRange: HistoryRange = HistoryRange.DAYS_30,
  val historySubTab: Int = 0, // 0 = chart, 1 = saved conversions
  val savedConversions: List<SavedConversion> = emptyList(),
  val calculator: CalculatorState = CalculatorState(),
  val initializedDefaultRate: Boolean = false,
) {
  fun rateByKey(key: RateKey): RateQuote? = rates.firstOrNull { it.key == key }

  val primaryRate: RateQuote?
    get() = rateByKey(preferences.defaultRateKey)
      ?: rateByKey(RateKey.USD_BCV)
      ?: rates.firstOrNull()

  val calculatorAmount: Double
    get() = calculator.rawInput.replace(",", ".").toDoubleOrNull() ?: 0.0

  val calculatorRateQuote: RateQuote?
    get() = rateByKey(calculator.selectedRateKey) ?: primaryRate

  val calculatorFromCode: String
    get() = if (calculator.invertToBolivares) {
      calculatorRateQuote?.currencyCode ?: "USD"
    } else {
      "VES"
    }

  val calculatorToCode: String
    get() = if (calculator.invertToBolivares) {
      "VES"
    } else {
      calculatorRateQuote?.currencyCode ?: "USD"
    }

  val calculatorResult: Double?
    get() {
      val quote = calculatorRateQuote ?: return null
      if (quote.rate <= 0.0) return null
      return if (calculator.invertToBolivares) {
        calculatorAmount * quote.rate
      } else {
        calculatorAmount / quote.rate
      }
    }

  fun filteredHistory(sourceKey: String): List<HistoryPoint> {
    val cutoff = Formatters.isoDaysAgo(historyRange.days)
    val series = historyAll.filter { it.sourceKey == sourceKey }
    val windowed = series.filter { it.dateIso >= cutoff }
    return if (windowed.size >= 2) windowed else series.takeLast(historyRange.days)
  }

  val historyStats: HistoryStats?
    get() {
      val official = filteredHistory(RateKey.USD_BCV.storageKey)
      if (official.size < 2) return null
      val minVal = official.minOf { it.rate }
      val maxVal = official.maxOf { it.rate }
      val first = official.first().rate
      val last = official.last().rate
      val change = if (first > 0.0) ((last - first) / first) * 100.0 else 0.0

      val parallelByDate = filteredHistory(RateKey.USD_PARALLEL.storageKey)
        .associate { it.dateIso to it.rate }
      val spreads = official.mapNotNull { off ->
        val par = parallelByDate[off.dateIso] ?: return@mapNotNull null
        if (off.rate > 0.0) ((par - off.rate) / off.rate) * 100.0 else null
      }
      val avgSpread = if (spreads.isNotEmpty()) spreads.average() else null

      return HistoryStats(
        minRate = minVal,
        maxRate = maxVal,
        changePercent = change,
        averageSpreadPercent = avgSpread,
      )
    }
}

private data class LocalUiSlice(
  val activeTab: AppTab = AppTab.RATES,
  val isSyncing: Boolean = false,
  val syncBannerMessage: String? = null,
  val historyRange: HistoryRange = HistoryRange.DAYS_30,
  val historySubTab: Int = 0,
  val calculator: CalculatorState = CalculatorState(),
  val initializedDefaultRate: Boolean = false,
)

class MainViewModel(
  private val repository: TasaRealRepository,
) : ViewModel() {

  private val localState = MutableStateFlow(LocalUiSlice())
  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val events = _events.asSharedFlow()

  val uiState: StateFlow<MainUiState> = combine(
    repository.preferences,
    repository.networkStatus,
    repository.rates,
    repository.history,
    repository.savedConversions,
  ) { prefs, net, rawRates, history, saved ->
    Triple(prefs to net, rawRates to history, saved)
  }.combine(localState) { (prefsNet, ratesHist, saved), local ->
    val (prefs, net) = prefsNet
    val (rawRates, history) = ratesHist

    val enrichedRates = buildDisplayRates(rawRates, history, prefs.manualRate)
    val bcv = enrichedRates.firstOrNull { it.key == RateKey.USD_BCV }?.rate
    val par = enrichedRates.firstOrNull { it.key == RateKey.USD_PARALLEL }?.rate
    val spread = if (bcv != null && par != null && bcv > 0.0) {
      val diff = par - bcv
      SpreadInfo(
        officialRate = bcv,
        parallelRate = par,
        differenceBs = diff,
        percentSpread = (diff / bcv) * 100.0,
        averageRate = (bcv + par) / 2.0,
      )
    } else null

    val effectiveCalc = if (!local.initializedDefaultRate) {
      local.calculator.copy(selectedRateKey = prefs.defaultRateKey)
    } else {
      local.calculator
    }

    MainUiState(
      activeTab = local.activeTab,
      preferences = prefs,
      networkStatus = net,
      isSyncing = local.isSyncing,
      syncBannerMessage = local.syncBannerMessage,
      rates = enrichedRates,
      spread = spread,
      historyAll = history,
      historyRange = local.historyRange,
      historySubTab = local.historySubTab,
      savedConversions = saved,
      calculator = effectiveCalc,
      initializedDefaultRate = local.initializedDefaultRate,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = MainUiState(),
  )

  init {
    // Attempt a smart low-power sync on cold launch (respects Wi-Fi-only & cache interval)
    viewModelScope.launch {
      sync(force = false, forceHistory = false, silent = true)
    }
  }

  private fun buildDisplayRates(
    rawRates: List<RateQuote>,
    history: List<HistoryPoint>,
    manualRate: Double?,
  ): List<RateQuote> {
    val officialHistory = history.filter { it.sourceKey == RateKey.USD_BCV.storageKey }
    val parallelHistory = history.filter { it.sourceKey == RateKey.USD_PARALLEL.storageKey }

    fun deltaFor(current: Double, series: List<HistoryPoint>): Double? {
      if (series.isEmpty()) return null
      val prev = series.lastOrNull { abs(it.rate - current) > 0.0001 }?.rate
        ?: series.dropLast(1).lastOrNull()?.rate
        ?: return null
      if (prev <= 0.0) return null
      return ((current - prev) / prev) * 100.0
    }

    val updated = rawRates.map { quote ->
      val delta = when (quote.key) {
        RateKey.USD_BCV -> deltaFor(quote.rate, officialHistory)
        RateKey.USD_PARALLEL -> deltaFor(quote.rate, parallelHistory)
        else -> null
      }
      quote.copy(deltaPercent = delta)
    }.toMutableList()

    val bcv = updated.firstOrNull { it.key == RateKey.USD_BCV }
    val par = updated.firstOrNull { it.key == RateKey.USD_PARALLEL }
    if (bcv != null && par != null) {
      updated.add(
        RateQuote(
          key = RateKey.AVERAGE,
          displayName = "Tasa Promedio",
          sourceLabel = "Media BCV / Paralelo",
          currencyCode = "USD",
          rate = (bcv.rate + par.rate) / 2.0,
          buy = null,
          sell = null,
          updatedAtIso = bcv.updatedAtIso,
          fetchedAtMillis = maxOf(bcv.fetchedAtMillis, par.fetchedAtMillis),
        ),
      )
    }

    if (manualRate != null && manualRate > 0.0) {
      updated.add(
        RateQuote(
          key = RateKey.MANUAL,
          displayName = "Tasa Manual",
          sourceLabel = "Personalizada · Offline",
          currencyCode = "USD",
          rate = manualRate,
          buy = null,
          sell = null,
          updatedAtIso = "",
          fetchedAtMillis = System.currentTimeMillis(),
        ),
      )
    }

    val order = listOf(
      RateKey.USD_BCV,
      RateKey.USD_PARALLEL,
      RateKey.AVERAGE,
      RateKey.EUR_BCV,
      RateKey.EUR_PARALLEL,
      RateKey.MANUAL,
    )
    return updated.sortedBy { order.indexOf(it.key).let { idx -> if (idx == -1) 99 else idx } }
  }

  fun selectTab(tab: AppTab) {
    localState.update { it.copy(activeTab = tab) }
  }

  fun openCalculatorWithRate(rateKey: RateKey) {
    localState.update {
      it.copy(
        activeTab = AppTab.CALCULATOR,
        calculator = it.calculator.copy(selectedRateKey = rateKey),
        initializedDefaultRate = true,
      )
    }
  }

  fun sync(force: Boolean = true, forceHistory: Boolean = false, silent: Boolean = false) {
    if (localState.value.isSyncing) return
    viewModelScope.launch {
      localState.update { it.copy(isSyncing = true, syncBannerMessage = null) }
      when (val result = repository.syncRates(force = force, forceHistory = forceHistory)) {
        is SyncResult.Success -> {
          localState.update { it.copy(isSyncing = false, syncBannerMessage = null) }
          if (!silent) {
            val msg = if (result.historyUpdated) {
              "Tasas e historial actualizados"
            } else {
              "Tasas actualizadas y guardadas offline"
            }
            _events.tryEmit(msg)
          }
        }
        is SyncResult.Offline -> {
          localState.update {
            it.copy(
              isSyncing = false,
              syncBannerMessage = "Sin conexión. Se conservan las últimas tasas guardadas.",
            )
          }
          if (!silent) _events.tryEmit("Sin conexión a internet")
        }
        is SyncResult.SkippedWifiOnly -> {
          localState.update {
            it.copy(
              isSyncing = false,
              syncBannerMessage = "Sincronización pausada: el modo \"Solo Wi-Fi\" está activo.",
            )
          }
          if (!silent) _events.tryEmit("Solo Wi-Fi activo — usa actualizar para forzar")
        }
        is SyncResult.SkippedThrottled -> {
          localState.update { it.copy(isSyncing = false) }
        }
        is SyncResult.Error -> {
          localState.update {
            it.copy(isSyncing = false, syncBannerMessage = result.message)
          }
          if (!silent) _events.tryEmit(result.message)
        }
      }
    }
  }

  fun dismissBanner() {
    localState.update { it.copy(syncBannerMessage = null) }
  }

  // Calculator actions
  fun selectCalcRate(key: RateKey) {
    localState.update {
      it.copy(
        calculator = it.calculator.copy(selectedRateKey = key),
        initializedDefaultRate = true,
      )
    }
  }

  fun swapCalcDirection() {
    localState.update {
      it.copy(
        calculator = it.calculator.copy(invertToBolivares = !it.calculator.invertToBolivares),
        initializedDefaultRate = true,
      )
    }
  }

  fun onKeypadPress(key: String) {
    localState.update { state ->
      val current = state.calculator.rawInput
      val next = when (key) {
        "C" -> "0"
        "DEL" -> if (current.length <= 1) "0" else current.dropLast(1)
        "," -> if (current.contains(",")) current else "$current,"
        "00" -> when {
          current == "0" -> "0"
          current.length >= 11 -> current
          current.contains(",") && current.substringAfter(",").length >= 2 -> current
          else -> current + "00"
        }
        else -> {
          if (current.length >= 12) current
          else if (current.contains(",") && current.substringAfter(",").length >= 2) current
          else if (current == "0") key
          else current + key
        }
      }
      state.copy(
        calculator = state.calculator.copy(rawInput = next),
        initializedDefaultRate = true,
      )
    }
  }

  fun setQuickAmount(amount: String) {
    localState.update {
      it.copy(
        calculator = it.calculator.copy(rawInput = amount),
        initializedDefaultRate = true,
      )
    }
  }

  fun saveCurrentConversion() {
    val state = uiState.value
    val quote = state.calculatorRateQuote ?: return
    val result = state.calculatorResult ?: return
    val input = state.calculatorAmount
    if (input <= 0.0) return

    viewModelScope.launch {
      repository.saveConversion(
        amountInput = input,
        fromCurrency = state.calculatorFromCode,
        toCurrency = state.calculatorToCode,
        resultAmount = result,
        rateKey = quote.key,
        rateLabel = quote.displayName,
        rateUsed = quote.rate,
      )
      _events.tryEmit("Conversión guardada")
    }
  }

  fun deleteSavedConversion(id: Long) {
    viewModelScope.launch {
      repository.deleteConversion(id)
    }
  }

  // History actions
  fun selectHistoryRange(range: HistoryRange) {
    localState.update { it.copy(historyRange = range) }
  }

  fun selectHistorySubTab(index: Int) {
    localState.update { it.copy(historySubTab = index) }
  }

  // Settings actions
  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun setEcoMode(enabled: Boolean) {
    viewModelScope.launch { repository.setEcoMode(enabled) }
  }

  fun setWifiOnly(enabled: Boolean) {
    viewModelScope.launch { repository.setWifiOnly(enabled) }
  }

  fun setSyncInterval(interval: SyncInterval) {
    viewModelScope.launch { repository.setSyncInterval(interval) }
  }

  fun setDefaultRateKey(key: RateKey) {
    viewModelScope.launch {
      repository.setDefaultRateKey(key)
      localState.update {
        it.copy(calculator = it.calculator.copy(selectedRateKey = key))
      }
    }
  }

  fun setDecimals(decimals: Int) {
    viewModelScope.launch { repository.setDecimals(decimals) }
  }

  fun saveManualRate(input: String): Boolean {
    val normalized = input.trim().replace(",", ".")
    val parsed = normalized.toDoubleOrNull()
    if (parsed == null || parsed <= 0.0) return false
    viewModelScope.launch {
      repository.setManualRate(parsed)
      _events.tryEmit("Tasa manual guardada: ${Formatters.formatRate(parsed, 2)}")
    }
    return true
  }

  fun clearManualRate() {
    viewModelScope.launch {
      repository.setManualRate(null)
      _events.tryEmit("Tasa manual eliminada")
    }
  }

  fun clearHistoryCache() {
    viewModelScope.launch {
      repository.clearHistoryCache()
      _events.tryEmit("Historial en caché limpiado")
    }
  }

  class Factory(private val repository: TasaRealRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
        return MainViewModel(repository) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
