package com.example.di

import android.content.Context
import com.example.data.TasaRealRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.TasaRealDatabase
import com.example.data.remote.DolarApiService
import com.example.data.remote.NetworkMonitor
import com.squareup.moshi.Moshi
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  private val httpCache = Cache(
    directory = File(appContext.cacheDir, "tasa_http_cache"),
    maxSize = 5L * 1024L * 1024L, // 5 MB disk cache for minimal storage footprint
  )

  private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
    .cache(httpCache)
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .writeTimeout(10, TimeUnit.SECONDS)
    .retryOnConnectionFailure(true)
    .build()

  private val moshi: Moshi = Moshi.Builder().build()

  private val apiService: DolarApiService = Retrofit.Builder()
    .baseUrl(DolarApiService.BASE_URL)
    .client(okHttpClient)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(DolarApiService::class.java)

  private val database = TasaRealDatabase.getInstance(appContext)
  private val preferencesRepository = PreferencesRepository(appContext)
  private val networkMonitor = NetworkMonitor(appContext)

  val repository: TasaRealRepository = TasaRealRepository(
    api = apiService,
    rateDao = database.exchangeRateDao(),
    historyDao = database.rateHistoryDao(),
    conversionDao = database.savedConversionDao(),
    preferencesRepo = preferencesRepository,
    networkMonitor = networkMonitor,
  )
}
