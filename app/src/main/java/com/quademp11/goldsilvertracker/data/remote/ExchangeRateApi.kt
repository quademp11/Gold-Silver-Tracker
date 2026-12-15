package com.quademp11.goldsilvertracker.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path

data class ExchangeRateResponse(
    val result: String? = null,
    val provider: String? = null,
    @SerializedName("base_code") val baseCode: String? = null,
    @SerializedName("time_last_update_unix") val timeLastUpdateUnix: Long? = null,
    @SerializedName("time_last_update_utc") val timeLastUpdateUtc: String? = null,
    @SerializedName("time_next_update_unix") val timeNextUpdateUnix: Long? = null,
    val rates: Map<String, Double>? = null,
    @SerializedName("error-type") val errorType: String? = null
)

interface ExchangeRateApi {
    @GET("v6/latest/{base}")
    suspend fun getLatest(@Path("base") base: String): ExchangeRateResponse
}