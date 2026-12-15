package com.quademp11.goldsilvertracker.widget

import com.quademp11.goldsilvertracker.data.model.MetalPrice

object WidgetDataFactory {
    fun build(
        pakistan: List<MetalPrice>,
        intl: List<MetalPrice>,
        portfolioValue: String?,
        unrealizedPl: String?
    ): WidgetData {
        val goldPkr = pakistan.firstOrNull { it.metal.name == "GOLD" }
        val silverPkr = pakistan.firstOrNull { it.metal.name == "SILVER" }
        val goldUsd = intl.firstOrNull { it.metal.name == "GOLD" }
        val silverUsd = intl.firstOrNull { it.metal.name == "SILVER" }
        val stale = (goldPkr?.isStale == true) || (silverPkr?.isStale == true) ||
            (goldUsd?.isStale == true) || (silverUsd?.isStale == true) ||
            goldPkr == null || silverPkr == null || goldUsd == null || silverUsd == null
        return WidgetData(
            goldPkr = goldPkr?.pricePerGram?.let { "PKR ${"%.0f".format(it)}/g" } ?: "—",
            silverPkr = silverPkr?.pricePerGram?.let { "PKR ${"%.0f".format(it)}/g" } ?: "—",
            goldUsd = goldUsd?.pricePerGram?.let { "USD ${"%.2f".format(it)}/g" } ?: "—",
            silverUsd = silverUsd?.pricePerGram?.let { "USD ${"%.2f".format(it)}/g" } ?: "—",
            portfolioValue = portfolioValue ?: "—",
            unrealizedPl = unrealizedPl ?: "—",
            lastUpdated = (goldPkr?.lastUpdatedEpochMillis ?: 0L).toString(),
            stale = stale
        )
    }
}