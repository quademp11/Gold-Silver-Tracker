package com.quademp11.goldsilvertracker.data.remote

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object MarketPriceProviders {

    const val GRAMS_PER_TOLA = 11.6638038
    const val GRAMS_PER_TROY_OUNCE = 31.1034768

    fun parseSarafa(response: SarafaRateResponse, fetchedAtMillis: Long): List<MetalPrice> {
        val result = mutableListOf<MetalPrice>()
        val goldTola = response.gold24Tola
        if (goldTola != null && goldTola > 0.0) {
            val perGram = goldTola / GRAMS_PER_TOLA
            val changePercent = if (response.change != null && goldTola - response.change != 0.0) {
                response.change / (goldTola - response.change) * 100.0
            } else null
            result.add(
                MetalPrice(
                    metal = MetalType.GOLD,
                    pricePerGram = perGram,
                    pricePerTola = goldTola,
                    dailyChangePercent = changePercent,
                    lastUpdatedEpochMillis = parseIsoMillis(response.updatedAt) ?: fetchedAtMillis,
                    currencyCode = "PKR",
                    source = "SarafaRate",
                    isStale = false
                )
            )
        }
        val silverTola = response.silverTola
        if (silverTola != null && silverTola > 0.0) {
            result.add(
                MetalPrice(
                    metal = MetalType.SILVER,
                    pricePerGram = silverTola / GRAMS_PER_TOLA,
                    pricePerTola = silverTola,
                    dailyChangePercent = null,
                    lastUpdatedEpochMillis = parseIsoMillis(response.updatedAt) ?: fetchedAtMillis,
                    currencyCode = "PKR",
                    source = "SarafaRate",
                    isStale = false
                )
            )
        }
        return result
    }

    fun parseGoldPrice(
        response: GoldPriceResponse,
        metal: MetalType,
        fetchedAtMillis: Long
    ): MetalPrice? {
        val code = if (metal == MetalType.GOLD) "XAU" else "XAG"
        val sym = response.symbols?.firstOrNull { it.symbol == code && (it.quoteCurrency == null || it.quoteCurrency == "USD") } ?: response.symbols?.firstOrNull { it.symbol == code } ?: return null
        val priceStr = sym.price ?: return null
        val pricePerOunce = try { java.math.BigDecimal(priceStr).toDouble() } catch (e: Exception) { return null }
        if (!pricePerOunce.isFinite() || pricePerOunce <= 0.0) return null
        val perGram = pricePerOunce / GRAMS_PER_TROY_OUNCE
        val perTola = perGram * GRAMS_PER_TOLA
        val currency = sym.quoteCurrency ?: "USD"
        return MetalPrice(
            metal = metal,
            pricePerGram = perGram,
            pricePerTola = perTola,
            dailyChangePercent = null,
            lastUpdatedEpochMillis = parseIsoMillis(sym.computedAt) ?: fetchedAtMillis,
            currencyCode = currency,
            source = "GoldPrice.dev",
            isStale = sym.isStale ?: false,
            delayedMinutes = response.delayedMinutes
        )
    }

    fun parseExchangeRate(response: ExchangeRateResponse): ExchangeRateSnapshot? {
        if (response.result != "success") return null
        val rate = response.rates?.get("PKR") ?: return null
        if (!rate.isFinite() || rate <= 0.0) return null
        return ExchangeRateSnapshot(
            from = Currency.USD,
            to = Currency.PKR,
            rate = rate,
            snapshotEpochMillis = (response.timeLastUpdateUnix ?: 0L) * 1000L
        )
    }

    private fun parseIsoMillis(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        // Try ISO-8601 with Z
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (f in formats) {
            try {
                val sdf = SimpleDateFormat(f, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val d = sdf.parse(value)
                if (d != null) return d.time
            } catch (e: Exception) {
                // try next
            }
        }
        return null
    }
}