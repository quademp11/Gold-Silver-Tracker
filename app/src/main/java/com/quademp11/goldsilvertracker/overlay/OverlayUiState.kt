package com.quademp11.goldsilvertracker.overlay

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import com.quademp11.goldsilvertracker.domain.FinancialCalculator
import com.quademp11.goldsilvertracker.domain.MetalFinancialSummary
import com.quademp11.goldsilvertracker.domain.UnitConverter

/** Live / stale state of the rates shown by the floating overlay. */
enum class OverlayRateStatus { LIVE, CACHED, OFFLINE, UNAVAILABLE }

data class OverlayMetalUi(
    val metal: MetalType,
    val heldGrams: Double = 0.0,
    val heldTola: Double = 0.0,
    val ratePerGram: Double? = null,
    val ratePerTola: Double? = null,
    val rateCurrencyCode: String? = null,
    val marketValue: Double? = null,
    val profitLoss: Double? = null,
    val profitLossPercent: Double? = null
)

data class OverlayPortfolioUi(
    val currencyCode: String = "PKR",
    val totalValue: Double? = null,
    val totalInvestment: Double = 0.0,
    val remainingCostBasis: Double? = null,
    val profitLoss: Double? = null,
    val profitLossPercent: Double? = null,
    val hasHoldings: Boolean = false,
    val mixedCurrenciesUnavailable: Boolean = false
)

data class OverlayUiState(
    val status: OverlayRateStatus = OverlayRateStatus.UNAVAILABLE,
    val lastUpdatedMillis: Long? = null,
    val market: Market = Market.PAKISTAN_LOCAL,
    val displayCurrency: Currency = Currency.PKR,
    val portfolio: OverlayPortfolioUi = OverlayPortfolioUi(),
    val gold: OverlayMetalUi = OverlayMetalUi(MetalType.GOLD),
    val silver: OverlayMetalUi = OverlayMetalUi(MetalType.SILVER),
    val goldRatePerTola: Double? = null,
    val silverRatePerTola: Double? = null,
    val marketCurrencyCode: String = "PKR",
    val hasStaleRates: Boolean = false
)

/**
 * Builds the floating dashboard state from saved holdings and market prices.
 * All profit and loss numbers come from [FinancialCalculator] so the overlay
 * never has a separate or made-up calculation system.
 */
object OverlayDataBuilder {

    private data class CurrencyTotals(
        val currency: Currency,
        val investment: Double,
        val remainingCostBasis: Double,
        val remainingGrams: Double,
        val marketValue: Double?,
        val profitLoss: Double?
    )

    fun build(
        purchases: List<Purchase>,
        sales: List<Sale>,
        prices: List<MetalPrice>,
        market: Market = Market.PAKISTAN_LOCAL,
        displayCurrency: Currency = Currency.PKR,
        exchangeRate: ExchangeRateSnapshot? = null,
        status: OverlayRateStatus? = null,
        isOffline: Boolean = false
    ): OverlayUiState {
        val goldPrice = prices.firstOrNull { it.metal == MetalType.GOLD && it.hasRate }
        val silverPrice = prices.firstOrNull { it.metal == MetalType.SILVER && it.hasRate }
        val goldPerGram = goldPrice?.let { perGram(it) }
        val silverPerGram = silverPrice?.let { perGram(it) }
        val goldPerTola = goldPrice?.let { perTola(it) }
            ?: goldPerGram?.let { it * UnitConverter.GRAMS_PER_TOLA }
        val silverPerTola = silverPrice?.let { perTola(it) }
            ?: silverPerGram?.let { it * UnitConverter.GRAMS_PER_TOLA }

        val rateCurrencyCode = goldPrice?.currencyCode?.takeIf { it.isNotBlank() }
            ?: silverPrice?.currencyCode?.takeIf { it.isNotBlank() }
            ?: market.currencyCode
        val rateCurrency = Currency.entries.firstOrNull { it.code == rateCurrencyCode }
            ?: runCatching { Currency.valueOf(market.currencyCode) }.getOrDefault(Currency.PKR)

        // Convert the market rate into each currency used by saved records so
        // the shared financial engine can value every bucket in its own currency.
        val presentCurrencies = (purchases.map { it.currency } + sales.map { it.currency }).distinct()
        val marketRates = linkedMapOf<Currency, Map<MetalType, Double?>>()
        presentCurrencies.forEach { currency ->
            val gold = convertRate(goldPerGram, rateCurrency, currency, exchangeRate)
            val silver = convertRate(silverPerGram, rateCurrency, currency, exchangeRate)
            if (gold != null || silver != null) {
                marketRates[currency] = mapOf(MetalType.GOLD to gold, MetalType.SILVER to silver)
            }
        }

        val summary = FinancialCalculator.calculate(
            purchases = purchases,
            sales = sales,
            marketRates = marketRates,
            exchangeRates = listOfNotNull(exchangeRate)
        )

        val byCurrency = summary.metals
            .groupBy { it.currency }
            .filterValues { list ->
                list.any {
                    it.totalInvestment > 0.0 || it.remainingGrams > 0.0 || it.remainingCostBasis > 0.0
                }
            }

        val groups = byCurrency.map { (currency, list) ->
            val remaining = list.sumOf { it.remainingGrams }.coerceAtLeast(0.0)
            val cost = list.sumOf { it.remainingCostBasis }.coerceAtLeast(0.0)
            val investment = list.sumOf { it.totalInvestment }
            val marketValue = if (remaining <= 0.0) {
                0.0
            } else {
                val withHoldings = list.filter { it.remainingGrams > 0.0 }
                if (withHoldings.all { it.hasMarketRate && it.marketRatePerGram != null }) {
                    withHoldings.sumOf { it.remainingGrams * it.marketRatePerGram!! }
                } else {
                    null
                }
            }
            CurrencyTotals(
                currency = currency,
                investment = investment,
                remainingCostBasis = cost,
                remainingGrams = remaining,
                marketValue = marketValue,
                profitLoss = marketValue?.minus(cost)
            )
        }

        val outputCurrency: Currency
        var totalInvestment = 0.0
        var totalCostBasis = 0.0
        var totalValue: Double? = 0.0
        var mixedUnavailable = false

        if (groups.isEmpty()) {
            outputCurrency = displayCurrency
            totalValue = 0.0
        } else {
            val converted = groups.map { g ->
                g to conversionFactor(g.currency, displayCurrency, exchangeRate)
            }
            if (converted.all { it.second != null }) {
                outputCurrency = displayCurrency
                converted.forEach { (g, factor) ->
                    val f = factor ?: 1.0
                    totalInvestment += g.investment * f
                    totalCostBasis += g.remainingCostBasis * f
                    if (g.marketValue == null) {
                        totalValue = null
                    } else if (totalValue != null) {
                        totalValue = totalValue!! + g.marketValue * f
                    }
                }
            } else {
                // Without an exchange rate, currencies are never added together.
                val primary = groups.firstOrNull { it.currency == displayCurrency }
                    ?: groups.sortedByDescending { it.investment }.first()
                outputCurrency = primary.currency
                totalInvestment = primary.investment
                totalCostBasis = primary.remainingCostBasis
                totalValue = primary.marketValue
                mixedUnavailable = groups.size > 1
            }
        }

        val totalPl = totalValue?.minus(totalCostBasis)
        val totalPlPercent = if (totalCostBasis > 0.0 && totalPl != null) {
            totalPl / totalCostBasis * 100.0
        } else {
            null
        }

        val portfolio = OverlayPortfolioUi(
            currencyCode = outputCurrency.code,
            totalValue = totalValue,
            totalInvestment = totalInvestment,
            remainingCostBasis = totalCostBasis,
            profitLoss = totalPl,
            profitLossPercent = totalPlPercent,
            hasHoldings = purchases.isNotEmpty(),
            mixedCurrenciesUnavailable = mixedUnavailable
        )

        val goldUi = buildMetalUi(
            metal = MetalType.GOLD,
            summaries = summary.metals.filter { it.metal == MetalType.GOLD },
            displayCurrency = outputCurrency,
            exchangeRate = exchangeRate,
            ratePerGram = goldPerGram,
            ratePerTola = goldPerTola,
            rateCurrencyCode = rateCurrencyCode
        )
        val silverUi = buildMetalUi(
            metal = MetalType.SILVER,
            summaries = summary.metals.filter { it.metal == MetalType.SILVER },
            displayCurrency = outputCurrency,
            exchangeRate = exchangeRate,
            ratePerGram = silverPerGram,
            ratePerTola = silverPerTola,
            rateCurrencyCode = rateCurrencyCode
        )

        val anyRate = goldPerGram != null || silverPerGram != null
        val effectiveStatus = status ?: when {
            isOffline -> OverlayRateStatus.OFFLINE
            !anyRate -> OverlayRateStatus.UNAVAILABLE
            prices.any { it.isStale } -> OverlayRateStatus.CACHED
            else -> OverlayRateStatus.LIVE
        }
        val lastUpdated = prices.mapNotNull { it.lastUpdatedEpochMillis }.maxOrNull()
        val hasStaleRates = anyRate &&
            (effectiveStatus == OverlayRateStatus.CACHED || effectiveStatus == OverlayRateStatus.OFFLINE)

        return OverlayUiState(
            status = effectiveStatus,
            lastUpdatedMillis = lastUpdated,
            market = market,
            displayCurrency = outputCurrency,
            portfolio = portfolio,
            gold = goldUi,
            silver = silverUi,
            goldRatePerTola = goldPerTola,
            silverRatePerTola = silverPerTola,
            marketCurrencyCode = rateCurrencyCode,
            hasStaleRates = hasStaleRates
        )
    }

    private fun buildMetalUi(
        metal: MetalType,
        summaries: List<MetalFinancialSummary>,
        displayCurrency: Currency,
        exchangeRate: ExchangeRateSnapshot?,
        ratePerGram: Double?,
        ratePerTola: Double?,
        rateCurrencyCode: String
    ): OverlayMetalUi {
        val heldGrams = summaries.sumOf { it.remainingGrams }.coerceAtLeast(0.0)
        var cost = 0.0
        var value: Double? = 0.0
        var pl: Double? = 0.0
        var conversionMissing = false

        summaries.forEach { ms ->
            if (ms.totalInvestment == 0.0 && ms.remainingGrams == 0.0 && ms.remainingCostBasis == 0.0) {
                return@forEach
            }
            val factor = conversionFactor(ms.currency, displayCurrency, exchangeRate)
            if (factor == null) {
                conversionMissing = true
                return@forEach
            }
            cost += ms.remainingCostBasis * factor
            val mvLocal = when {
                ms.remainingGrams <= 0.0 -> 0.0
                ms.hasMarketRate && ms.marketRatePerGram != null ->
                    ms.remainingGrams * ms.marketRatePerGram
                else -> null
            }
            val plLocal = mvLocal?.minus(ms.remainingCostBasis)
            if (mvLocal == null) {
                value = null
            } else if (value != null) {
                value = value!! + mvLocal * factor
            }
            if (plLocal == null) {
                pl = null
            } else if (pl != null) {
                pl = pl!! + plLocal * factor
            }
        }

        if (conversionMissing) {
            value = null
            pl = null
            cost = 0.0
        }
        val plPercent = if (cost > 0.0 && pl != null) pl / cost * 100.0 else null

        return OverlayMetalUi(
            metal = metal,
            heldGrams = heldGrams,
            heldTola = UnitConverter.tolaFromGrams(heldGrams),
            ratePerGram = ratePerGram,
            ratePerTola = ratePerTola,
            rateCurrencyCode = rateCurrencyCode,
            marketValue = value,
            profitLoss = pl,
            profitLossPercent = plPercent
        )
    }

    private fun perGram(price: MetalPrice): Double? {
        val value = price.pricePerGram
            ?: price.pricePerTola?.let { it / UnitConverter.GRAMS_PER_TOLA }
        return value?.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun perTola(price: MetalPrice): Double? {
        val value = price.pricePerTola
            ?: price.pricePerGram?.let { it * UnitConverter.GRAMS_PER_TOLA }
        return value?.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun convertRate(
        rate: Double?,
        from: Currency,
        to: Currency,
        exchangeRate: ExchangeRateSnapshot?
    ): Double? {
        if (rate == null) return null
        val factor = conversionFactor(from, to, exchangeRate) ?: return null
        return rate * factor
    }

    internal fun conversionFactor(
        from: Currency,
        to: Currency,
        exchangeRate: ExchangeRateSnapshot?
    ): Double? {
        if (from == to) return 1.0
        val snap = exchangeRate ?: return null
        if (!snap.rate.isFinite() || snap.rate <= 0.0) return null
        return when {
            snap.from == from && snap.to == to -> snap.rate
            snap.from == to && snap.to == from -> 1.0 / snap.rate
            else -> null
        }
    }
}
