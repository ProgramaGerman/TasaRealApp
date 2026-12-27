package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    ExchangeRateEntity::class,
    RateHistoryEntity::class,
    SavedConversionEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class TasaRealDatabase : RoomDatabase() {
  abstract fun exchangeRateDao(): ExchangeRateDao
  abstract fun rateHistoryDao(): RateHistoryDao
  abstract fun savedConversionDao(): SavedConversionDao

  companion object {
    @Volatile private var instance: TasaRealDatabase? = null

    fun getInstance(context: Context): TasaRealDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          TasaRealDatabase::class.java,
          "tasa_real.db",
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { instance = it }
      }
  }
}
