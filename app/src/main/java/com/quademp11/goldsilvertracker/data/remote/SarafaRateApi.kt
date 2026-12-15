package com.quademp11.goldsilvertracker.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET

data class SarafaBoard(
    val date: String? = null,
    val time: String? = null,
    val rate: Double? = null
)

data class SarafaRateResponse(
    val date: String? = null,
    @SerializedName("gold24Tola") val gold24Tola: Double? = null,
    @SerializedName("silverTola") val silverTola: Double? = null,
    val updatedAt: String? = null,
    val change: Double? = null,
    val board: SarafaBoard? = null
)

interface SarafaRateApi {
    @GET("rate.json")
    suspend fun getRate(): SarafaRateResponse
}