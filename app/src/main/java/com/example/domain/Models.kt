package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class ThemeMode(val storageValue: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark"),
  OLED("oled");

  companion object {
    fun fromStorage(value: String?): ThemeMode =
      entries.firstOrNull { it.storageValue == value } ?: SYSTEM
  }
}

enum class RateKey(
  val storageKey: String,
  val shortLabel: String,
  val currencyCode: String,
) {
  USD_BCV("usd_oficial", "BCV", "USD"),
  USD_PARALLEL("usd_paralelo", "Paralelo", "USD"),
  AVERAGE("promedio", "Promedio", "USD"),
  EUR_BCV("eur_oficial", "Euro BCV", "EUR"),
  EUR_PARALLEL("eur_paralelo", "Euro Par.", "EUR"),
  MANUAL("manual", "Manual", "USD");

  companion object {
    fun fromStorage(value: String?): RateKey =
      entries.firstOrNull { it.storageKey == value } ?: USD_BCV
  }
}

enum class SyncInterval(val minutes: Int, val labelEs: String) {
  MANUAL(0, "Solo manual"),
  MIN_15(15, "15 min"),
  MIN_30(30, "30 min"),
  HOUR_1(60, "1 hora"),
  HOUR_4(240, "4 horas");

  companion object {
    fun fromMinutes(minutes: Int): SyncInterval =
      entries.firstOrNull { it.minutes == minutes } ?: MIN_15
  }
}

enum class HistoryRange(val days: Int, val label: String) {
  DAYS_7(7, "7D"),
  DAYS_30(30, "30D"),
  DAYS_90(90, "90D"),
}

enum class AppTab {
  RATES,
  CALCULATOR,
  HISTORY,
  SETTINGS,
}

data class RateQuote(
  val key: RateKey,
  val displayName: String,
  val sourceLabel: String,
  val currencyCode: String,
  val rate: Double,
  val buy: Double?,
  val sell: Double?,
  val updatedAtIso: String,
  val fetchedAtMillis: Long,
  val deltaPercent: Double? = null,
)

data class HistoryPoint(
  val dateIso: String,
  val sourceKey: String,
  val rate: Double,
)

data class SavedConversion(
  val id: Long,
  val amountInput: Double,
  val fromCurrency: String,
  val toCurrency: String,
  val resultAmount: Double,
  val rateKey: String,
  val rateLabel: String,
  val rateUsed: Double,
  val createdAtMillis: Long,
)

data class AppPreferences(
  val themeMode: ThemeMode = ThemeMode.OLED,
  val ecoMode: Boolean = false,
  val wifiOnlySync: Boolean = false,
  val syncInterval: SyncInterval = SyncInterval.MIN_15,
  val defaultRateKey: RateKey = RateKey.USD_BCV,
  val decimals: Int = 2,
  val manualRate: Double? = null,
  val lastSyncMillis: Long = 0L,
  val lastHistorySyncMillis: Long = 0L,
)

data class NetworkStatus(
  val isOnline: Boolean = false,
  val isWifi: Boolean = false,
)

sealed class SyncResult {
  data class Success(val updatedCount: Int, val historyUpdated: Boolean) : SyncResult()
  data object SkippedThrottled : SyncResult()
  data object SkippedWifiOnly : SyncResult()
  data object Offline : SyncResult()
  data class Error(val message: String) : SyncResult()
}

object Formatters {
  private val veSymbols = DecimalFormatSymbols(Locale("es", "VE")).apply {
    decimalSeparator = ','
    groupingSeparator = '.'
  }

  fun formatAmount(value: Double, decimals: Int = 2): String {
    val pattern = if (decimals <= 0) "#,##0" else "#,##0." + "0".repeat(decimals)
    return DecimalFormat(pattern, veSymbols).format(value)
  }

  fun formatRate(value: Double, decimals: Int = 2): String =
    "Bs. ${formatAmount(value, decimals)}"

  fun formatCurrency(value: Double, code: String, decimals: Int = 2): String {
    val prefix = when (code.uppercase(Locale.ROOT)) {
      "VES", "BS" -> "Bs. "
      "EUR" -> "€ "
      else -> "$ "
    }
    return "$prefix${formatAmount(value, decimals)}"
  }

  fun formatDelta(deltaPercent: Double): String {
    val sign = if (deltaPercent >= 0) "+" else "−"
    return "$sign${formatAmount(abs(deltaPercent), 2)}%"
  }

  fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (timestampMillis <= 0L) return "Nunca"
    val diffSec = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
      diffSec < 60 -> "hace unos seg."
      diffSec < 3600 -> "hace ${diffSec / 60} min"
      diffSec < 86400 -> "hace ${diffSec / 3600} h"
      else -> "hace ${diffSec / 86400} d"
    }
  }

  fun formatIsoDateShort(dateIso: String): String {
    return runCatching {
      val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val date = parser.parse(dateIso.take(10)) ?: return@runCatching dateIso.take(10)
      SimpleDateFormat("d MMM", Locale("es", "VE")).format(date)
    }.getOrDefault(dateIso.take(10))
  }

  fun formatTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Nunca"
    return runCatching {
      SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "VE")).format(Date(timestampMillis))
    }.getOrDefault("—")
  }

  fun isoDaysAgo(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }
}
