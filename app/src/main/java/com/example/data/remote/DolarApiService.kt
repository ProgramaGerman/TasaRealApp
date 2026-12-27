package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET

@JsonClass(generateAdapter = true)
data class DolarApiQuoteDto(
  @Json(name = "fuente") val fuente: String? = null,
  @Json(name = "nombre") val nombre: String? = null,
  @Json(name = "moneda") val moneda: String? = null,
  @Json(name = "compra") val compra: Double? = null,
  @Json(name = "venta") val venta: Double? = null,
  @Json(name = "promedio") val promedio: Double? = null,
  @Json(name = "fechaActualizacion") val fechaActualizacion: String? = null,
)

@JsonClass(generateAdapter = true)
data class DolarApiHistoryDto(
  @Json(name = "fecha") val fecha: String? = null,
  @Json(name = "compra") val compra: Double? = null,
  @Json(name = "venta") val venta: Double? = null,
  @Json(name = "promedio") val promedio: Double? = null,
)

// Respuesta de la API web de Tasa Real (fuente oficial del BCV + paralelo de DolarApi)
@JsonClass(generateAdapter = true)
data class TasaRealWebQuoteDto(
  @Json(name = "key") val key: String? = null,
  @Json(name = "displayName") val displayName: String? = null,
  @Json(name = "sourceLabel") val sourceLabel: String? = null,
  @Json(name = "currencyCode") val currencyCode: String? = null,
  @Json(name = "rate") val rate: Double? = null,
  @Json(name = "updatedAtIso") val updatedAtIso: String? = null,
)

@JsonClass(generateAdapter = true)
data class TasaRealWebDataDto(
  @Json(name = "quotes") val quotes: List<TasaRealWebQuoteDto>? = null,
)

@JsonClass(generateAdapter = true)
data class TasaRealWebResponseDto(
  @Json(name = "success") val success: Boolean = false,
  @Json(name = "data") val data: TasaRealWebDataDto? = null,
)

interface DolarApiService {
  @GET("https://tasa-real.vercel.app/api/tasas")
  suspend fun getWebRates(): TasaRealWebResponseDto

  @GET("v1/dolares")
  suspend fun getDolares(): List<DolarApiQuoteDto>

  @GET("v1/euros")
  suspend fun getEuros(): List<DolarApiQuoteDto>

  @GET("v1/historicos/dolares/oficial")
  suspend fun getOfficialHistory(): List<DolarApiHistoryDto>

  @GET("v1/historicos/dolares/paralelo")
  suspend fun getParallelHistory(): List<DolarApiHistoryDto>

  companion object {
    const val BASE_URL = "https://ve.dolarapi.com/"
    const val WEB_APP_URL = "https://tasa-real.vercel.app/"
  }
}
