package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

/** Alias for [FinancialCalculator]. */
object FinancialEngine {
    fun calculate(purchases: List<Purchase>, sales: List<Sale>, marketRates: Map<Currency, Map<MetalType, Double?>> = emptyMap(), exchangeRates: List<ExchangeRateSnapshot> = emptyList()) =
        FinancialCalculator.calculate(purchases, sales, marketRates, exchangeRates)
    fun weightedAveragePurchaseRate(p: List<Purchase>) = FinancialCalculator.weightedAveragePurchaseRate(p)
    fun weightedAveragePurchaseRate(p: List<Purchase>, c: Currency) = FinancialCalculator.weightedAveragePurchaseRate(p, c)
    fun totalPurchasedGrams(p: List<Purchase>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalPurchasedGrams(p, m, c)
    fun totalSoldGrams(s: List<Sale>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalSoldGrams(s, m, c)
    fun totalInvestment(p: List<Purchase>, c: Currency? = null) = FinancialCalculator.totalInvestment(p, c)
    fun remainingCostBasis(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.remainingCostBasis(p, s, c)
    fun realizedProfitLoss(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.realizedProfitLoss(p, s, c)
    fun realizedProfitLossByCurrency(p: List<Purchase>, s: List<Sale>) = FinancialCalculator.realizedProfitLossByCurrency(p, s)
    fun unrealizedProfitLoss(g: Double, cost: Double, price: Double?) = FinancialCalculator.unrealizedProfitLoss(g, cost, price)
}

/** Alias for [FinancialCalculator]. */
object FinanceCalculator {
    fun calculate(purchases: List<Purchase>, sales: List<Sale>, marketRates: Map<Currency, Map<MetalType, Double?>> = emptyMap(), exchangeRates: List<ExchangeRateSnapshot> = emptyList()) =
        FinancialCalculator.calculate(purchases, sales, marketRates, exchangeRates)
    fun weightedAveragePurchaseRate(p: List<Purchase>) = FinancialCalculator.weightedAveragePurchaseRate(p)
    fun weightedAveragePurchaseRate(p: List<Purchase>, c: Currency) = FinancialCalculator.weightedAveragePurchaseRate(p, c)
    fun totalPurchasedGrams(p: List<Purchase>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalPurchasedGrams(p, m, c)
    fun totalSoldGrams(s: List<Sale>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalSoldGrams(s, m, c)
    fun totalInvestment(p: List<Purchase>, c: Currency? = null) = FinancialCalculator.totalInvestment(p, c)
    fun remainingCostBasis(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.remainingCostBasis(p, s, c)
    fun realizedProfitLoss(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.realizedProfitLoss(p, s, c)
    fun realizedProfitLossByCurrency(p: List<Purchase>, s: List<Sale>) = FinancialCalculator.realizedProfitLossByCurrency(p, s)
    fun unrealizedProfitLoss(g: Double, cost: Double, price: Double?) = FinancialCalculator.unrealizedProfitLoss(g, cost, price)
}

/** Alias for [FinancialCalculator]. */
object ProfitLossCalculator {
    fun calculate(purchases: List<Purchase>, sales: List<Sale>, marketRates: Map<Currency, Map<MetalType, Double?>> = emptyMap(), exchangeRates: List<ExchangeRateSnapshot> = emptyList()) =
        FinancialCalculator.calculate(purchases, sales, marketRates, exchangeRates)
    fun weightedAveragePurchaseRate(p: List<Purchase>) = FinancialCalculator.weightedAveragePurchaseRate(p)
    fun weightedAveragePurchaseRate(p: List<Purchase>, c: Currency) = FinancialCalculator.weightedAveragePurchaseRate(p, c)
    fun totalPurchasedGrams(p: List<Purchase>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalPurchasedGrams(p, m, c)
    fun totalSoldGrams(s: List<Sale>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalSoldGrams(s, m, c)
    fun totalInvestment(p: List<Purchase>, c: Currency? = null) = FinancialCalculator.totalInvestment(p, c)
    fun remainingCostBasis(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.remainingCostBasis(p, s, c)
    fun realizedProfitLoss(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.realizedProfitLoss(p, s, c)
    fun realizedProfitLossByCurrency(p: List<Purchase>, s: List<Sale>) = FinancialCalculator.realizedProfitLossByCurrency(p, s)
    fun unrealizedProfitLoss(g: Double, cost: Double, price: Double?) = FinancialCalculator.unrealizedProfitLoss(g, cost, price)
}

/** Alias for [FinancialCalculator]. */
object FinancialCalculationEngine {
    fun calculate(purchases: List<Purchase>, sales: List<Sale>, marketRates: Map<Currency, Map<MetalType, Double?>> = emptyMap(), exchangeRates: List<ExchangeRateSnapshot> = emptyList()) =
        FinancialCalculator.calculate(purchases, sales, marketRates, exchangeRates)
    fun weightedAveragePurchaseRate(p: List<Purchase>) = FinancialCalculator.weightedAveragePurchaseRate(p)
    fun weightedAveragePurchaseRate(p: List<Purchase>, c: Currency) = FinancialCalculator.weightedAveragePurchaseRate(p, c)
    fun totalPurchasedGrams(p: List<Purchase>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalPurchasedGrams(p, m, c)
    fun totalSoldGrams(s: List<Sale>, m: MetalType? = null, c: Currency? = null) = FinancialCalculator.totalSoldGrams(s, m, c)
    fun totalInvestment(p: List<Purchase>, c: Currency? = null) = FinancialCalculator.totalInvestment(p, c)
    fun remainingCostBasis(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.remainingCostBasis(p, s, c)
    fun realizedProfitLoss(p: List<Purchase>, s: List<Sale>, c: Currency? = null) = FinancialCalculator.realizedProfitLoss(p, s, c)
    fun realizedProfitLossByCurrency(p: List<Purchase>, s: List<Sale>) = FinancialCalculator.realizedProfitLossByCurrency(p, s)
    fun unrealizedProfitLoss(g: Double, cost: Double, price: Double?) = FinancialCalculator.unrealizedProfitLoss(g, cost, price)
}
