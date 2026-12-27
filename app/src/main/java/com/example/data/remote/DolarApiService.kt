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
  @Json(name = "fuente") val fuente: String? = null,
  @Json(name = "compra") val compra: Double? = null,
  @Json(name = "venta") val venta: Double? = null,
  @Json(name = "promedio") val promedio: Double? = null,
  @Json(name = "fecha") val fecha: String? = null,
)

interface DolarApiService {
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
  }
}
