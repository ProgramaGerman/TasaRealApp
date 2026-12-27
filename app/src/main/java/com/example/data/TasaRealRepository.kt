package com.example.data

import com.example.data.local.ExchangeRateDao
import com.example.data.local.ExchangeRateEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RateHistoryDao
import com.example.data.local.RateHistoryEntity
import com.example.data.local.SavedConversionDao
import com.example.data.local.SavedConversionEntity
import com.example.data.remote.DolarApiHistoryDto
import com.example.data.remote.DolarApiQuoteDto
import com.example.data.remote.DolarApiService
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.TasaRealWebQuoteDto
import com.example.domain.AppPreferences
import com.example.domain.HistoryPoint
import com.example.domain.NetworkStatus
import com.example.domain.RateKey
import com.example.domain.RateQuote
import com.example.domain.SavedConversion
import com.example.domain.SyncInterval
import com.example.domain.SyncResult
import com.example.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

class TasaRealRepository(
  private val api: DolarApiService,
  private val rateDao: ExchangeRateDao,
  private val historyDao: RateHistoryDao,
  private val conversionDao: SavedConversionDao,
  private val preferencesRepo: PreferencesRepository,
  private val networkMonitor: NetworkMonitor,
) {

  val preferences: Flow<AppPreferences> = preferencesRepo.preferences
  val networkStatus: Flow<NetworkStatus> = networkMonitor.status

  val rates: Flow<List<RateQuote>> = rateDao.observeAll().map { entities ->
    entities.map { entity ->
      RateQuote(
        key = RateKey.fromStorage(entity.key),
        displayName = entity.displayName,
        sourceLabel = entity.sourceLabel,
        currencyCode = entity.currencyCode,
        rate = entity.rate,
        buy = entity.buy,
        sell = entity.sell,
        updatedAtIso = entity.updatedAtIso,
        fetchedAtMillis = entity.fetchedAtMillis,
      )
    }
  }

  val history: Flow<List<HistoryPoint>> = historyDao.observeAll().map { entities ->
    entities.map {
      HistoryPoint(
        dateIso = it.dateIso,
        sourceKey = it.sourceKey,
        rate = it.rate,
      )
    }
  }

  val savedConversions: Flow<List<SavedConversion>> = conversionDao.observeAll().map { entities ->
    entities.map {
      SavedConversion(
        id = it.id,
        amountInput = it.amountInput,
        fromCurrency = it.fromCurrency,
        toCurrency = it.toCurrency,
        resultAmount = it.resultAmount,
        rateKey = it.rateKey,
        rateLabel = it.rateLabel,
        rateUsed = it.rateUsed,
        createdAtMillis = it.createdAtMillis,
      )
    }
  }

  suspend fun syncRates(
    force: Boolean = false,
    forceHistory: Boolean = false,
  ): SyncResult = withContext(Dispatchers.IO) {
    val prefs = preferencesRepo.current()
    val net = networkMonitor.currentStatus()
    if (!net.isOnline) {
      return@withContext SyncResult.Offline
    }

    if (!force && prefs.wifiOnlySync && !net.isWifi) {
      return@withContext SyncResult.SkippedWifiOnly
    }

    val now = System.currentTimeMillis()
    if (!force && !forceHistory) {
      val intervalMillis = prefs.syncInterval.minutes * 60_000L
      if (prefs.syncInterval == SyncInterval.MANUAL && prefs.lastSyncMillis > 0L) {
        return@withContext SyncResult.SkippedThrottled
      }
      if (intervalMillis > 0L && prefs.lastSyncMillis > 0L && (now - prefs.lastSyncMillis) < intervalMillis) {
        return@withContext SyncResult.SkippedThrottled
      }
    }

    val shouldFetchHistory = forceHistory || (
      !prefs.ecoMode &&
        (prefs.lastHistorySyncMillis == 0L || (now - prefs.lastHistorySyncMillis) > HISTORY_TTL_MILLIS)
      )

    try {
      // Burst all required requests concurrently so the cellular/Wi-Fi radio sleeps sooner
      val entities = mutableListOf<ExchangeRateEntity>()
      var historyUpdated = false

      coroutineScope {
        // La API web publica la tasa oficial directa del BCV (evita el retraso de DolarApi),
        // con el paralelo ya resuelto. Si falla, se usa DolarApi como respaldo.
        val webDeferred = async { runCatching { api.getWebRates() } }
        val offHistDeferred = if (shouldFetchHistory) {
          async { runCatching { api.getOfficialHistory() } }
        } else null
        val parHistDeferred = if (shouldFetchHistory) {
          async { runCatching { api.getParallelHistory() } }
        } else null

        val webRes = webDeferred.await()
        val webQuotes = webRes.getOrNull()?.data?.quotes.orEmpty()
        if (webRes.getOrNull()?.success == true) {
          entities.addAll(webQuotes.mapNotNull { it.toEntity(nowMillis = now) })
        }

        if (entities.isEmpty()) {
          val dolaresRes = runCatching { api.getDolares() }
          val eurosRes = runCatching { api.getEuros() }
          dolaresRes.getOrNull()?.forEach { dto ->
            dto.toEntity(prefix = "usd", nowMillis = now)?.let { entities.add(it) }
          }
          eurosRes.getOrNull()?.forEach { dto ->
            dto.toEntity(prefix = "eur", nowMillis = now)?.let { entities.add(it) }
          }
          if (entities.isEmpty()) {
            val error = webRes.exceptionOrNull() ?: dolaresRes.exceptionOrNull()
              ?: eurosRes.exceptionOrNull()
            throw error ?: IOException("Respuesta vacía del servidor")
          }
        }

        rateDao.upsertAll(entities)
        preferencesRepo.setLastSyncMillis(now)

        if (shouldFetchHistory && offHistDeferred != null && parHistDeferred != null) {
          val historyEntities = mutableListOf<RateHistoryEntity>()
          offHistDeferred.await().getOrNull()?.let { list ->
            historyEntities.addAll(list.toHistoryEntities(RateKey.USD_BCV.storageKey))
          }
          parHistDeferred.await().getOrNull()?.let { list ->
            historyEntities.addAll(list.toHistoryEntities(RateKey.USD_PARALLEL.storageKey))
          }
          if (historyEntities.isNotEmpty()) {
            historyDao.upsertAll(historyEntities)
            preferencesRepo.setLastHistorySyncMillis(now)
            historyUpdated = true
          }
        }
      }

      SyncResult.Success(updatedCount = entities.size, historyUpdated = historyUpdated)
    } catch (e: IOException) {
      SyncResult.Error("No se pudo conectar con ve.dolarapi.com. Se conservan los datos locales.")
    } catch (e: Exception) {
      SyncResult.Error("Error al procesar cotizaciones: ${e.localizedMessage ?: "desconocido"}")
    }
  }

  suspend fun saveConversion(
    amountInput: Double,
    fromCurrency: String,
    toCurrency: String,
    resultAmount: Double,
    rateKey: RateKey,
    rateLabel: String,
    rateUsed: Double,
  ) {
    conversionDao.insert(
      SavedConversionEntity(
        amountInput = amountInput,
        fromCurrency = fromCurrency,
        toCurrency = toCurrency,
        resultAmount = resultAmount,
        rateKey = rateKey.storageKey,
        rateLabel = rateLabel,
        rateUsed = rateUsed,
        createdAtMillis = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun deleteConversion(id: Long) {
    conversionDao.deleteById(id)
  }

  suspend fun clearHistoryCache() {
    historyDao.clearAll()
    preferencesRepo.setLastHistorySyncMillis(0L)
  }

  suspend fun setThemeMode(mode: ThemeMode) = preferencesRepo.setThemeMode(mode)
  suspend fun setEcoMode(enabled: Boolean) = preferencesRepo.setEcoMode(enabled)
  suspend fun setWifiOnly(enabled: Boolean) = preferencesRepo.setWifiOnly(enabled)
  suspend fun setSyncInterval(interval: SyncInterval) = preferencesRepo.setSyncInterval(interval)
  suspend fun setDefaultRateKey(key: RateKey) = preferencesRepo.setDefaultRateKey(key)
  suspend fun setDecimals(decimals: Int) = preferencesRepo.setDecimals(decimals)
  suspend fun setManualRate(rate: Double?) = preferencesRepo.setManualRate(rate)

  private fun TasaRealWebQuoteDto.toEntity(nowMillis: Long): ExchangeRateEntity? {
    val key = key ?: return null
    val value = rate?.takeIf { it > 0.0 } ?: return null
    return ExchangeRateEntity(
      key = key,
      displayName = displayName ?: key,
      sourceLabel = sourceLabel ?: "",
      currencyCode = currencyCode ?: "USD",
      rate = value,
      buy = null,
      sell = null,
      updatedAtIso = updatedAtIso ?: "",
      fetchedAtMillis = nowMillis,
    )
  }

  private fun DolarApiQuoteDto.toEntity(prefix: String, nowMillis: Long): ExchangeRateEntity? {
    val sourceRaw = (fuente ?: nombre ?: return null).lowercase(Locale.ROOT)
    val value = promedio?.takeIf { it > 0.0 }
      ?: venta?.takeIf { it > 0.0 }
      ?: compra?.takeIf { it > 0.0 }
      ?: return null

    val key = when {
      prefix == "usd" && sourceRaw.contains("oficial") -> RateKey.USD_BCV
      prefix == "usd" && sourceRaw.contains("paralelo") -> RateKey.USD_PARALLEL
      prefix == "eur" && sourceRaw.contains("oficial") -> RateKey.EUR_BCV
      prefix == "eur" && sourceRaw.contains("paralelo") -> RateKey.EUR_PARALLEL
      else -> return null
    }

    val (displayName, sourceLabel, currency) = when (key) {
      RateKey.USD_BCV -> Triple("Dólar BCV", "Oficial · BCV", "USD")
      RateKey.USD_PARALLEL -> Triple("Dólar Paralelo", "Mercado · Ref. P2P", "USD")
      RateKey.EUR_BCV -> Triple("Euro BCV", "Oficial · BCV", "EUR")
      RateKey.EUR_PARALLEL -> Triple("Euro Paralelo", "Mercado · Ref. P2P", "EUR")
      else -> return null
    }

    return ExchangeRateEntity(
      key = key.storageKey,
      displayName = displayName,
      sourceLabel = sourceLabel,
      currencyCode = currency,
      rate = value,
      buy = compra?.takeIf { it > 0.0 },
      sell = venta?.takeIf { it > 0.0 },
      updatedAtIso = fechaActualizacion ?: "",
      fetchedAtMillis = nowMillis,
    )
  }

  private fun List<DolarApiHistoryDto>.toHistoryEntities(sourceKey: String): List<RateHistoryEntity> {
    // Keep only the latest 180 daily points per series to minimize SQLite storage & memory
    return this.asSequence()
      .mapNotNull { dto ->
        val date = dto.fecha?.take(10)?.takeIf { it.length == 10 } ?: return@mapNotNull null
        val value = dto.promedio?.takeIf { it > 0.0 }
          ?: dto.venta?.takeIf { it > 0.0 }
          ?: dto.compra?.takeIf { it > 0.0 }
          ?: return@mapNotNull null
        RateHistoryEntity(sourceKey = sourceKey, dateIso = date, rate = value)
      }
      .sortedBy { it.dateIso }
      .toList()
      .takeLast(180)
  }

  companion object {
    private const val HISTORY_TTL_MILLIS = 6L * 60L * 60L * 1000L
    const val WEB_APP_URL = "https://tasa-real.vercel.app/"
  }
}
