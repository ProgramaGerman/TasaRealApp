package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {
  @Query("SELECT * FROM exchange_rates")
  fun observeAll(): Flow<List<ExchangeRateEntity>>

  @Query("SELECT * FROM exchange_rates")
  suspend fun getAll(): List<ExchangeRateEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(rates: List<ExchangeRateEntity>)

  @Query("DELETE FROM exchange_rates")
  suspend fun clearAll()
}

@Dao
interface RateHistoryDao {
  @Query("SELECT * FROM rate_history ORDER BY dateIso ASC")
  fun observeAll(): Flow<List<RateHistoryEntity>>

  @Query("SELECT COUNT(*) FROM rate_history")
  fun observeCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(points: List<RateHistoryEntity>)

  @Query("DELETE FROM rate_history")
  suspend fun clearAll()
}

@Dao
interface SavedConversionDao {
  @Query("SELECT * FROM saved_conversions ORDER BY createdAtMillis DESC")
  fun observeAll(): Flow<List<SavedConversionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: SavedConversionEntity)

  @Query("DELETE FROM saved_conversions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM saved_conversions")
  suspend fun clearAll()
}
