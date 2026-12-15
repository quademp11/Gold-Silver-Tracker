package com.quademp11.goldsilvertracker.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

data class GoldPriceSymbol(
    val symbol: String? = null,
    @SerializedName("quote_currency") val quoteCurrency: String? = null,
    val unit: String? = null,
    @SerializedName("contract_type") val contractType: String? = null,
    val price: String? = null,
    @SerializedName("is_stale") val isStale: Boolean? = null,
    @SerializedName("computed_at") val computedAt: String? = null
)

data class GoldPriceResponse(
    val symbols: List<GoldPriceSymbol>? = null,
    @SerializedName("delayed_minutes") val delayedMinutes: Int? = null,
    val error: String? = null
)

interface GoldPriceApi {
    @GET("v1/prices")
    suspend fun getPrices(
        @Query("symbol") symbol: String? = null
    ): GoldPriceResponse
}