package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exchange_rates")
data class ExchangeRateEntity(
  @PrimaryKey val key: String,
  val displayName: String,
  val sourceLabel: String,
  val currencyCode: String,
  val rate: Double,
  val buy: Double?,
  val sell: Double?,
  val updatedAtIso: String,
  val fetchedAtMillis: Long,
)

@Entity(
  tableName = "rate_history",
  primaryKeys = ["sourceKey", "dateIso"],
)
data class RateHistoryEntity(
  val sourceKey: String,
  val dateIso: String,
  val rate: Double,
)

@Entity(tableName = "saved_conversions")
data class SavedConversionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val amountInput: Double,
  val fromCurrency: String,
  val toCurrency: String,
  val resultAmount: Double,
  val rateKey: String,
  val rateLabel: String,
  val rateUsed: Double,
  val createdAtMillis: Long,
)
