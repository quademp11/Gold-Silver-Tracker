package com.quademp11.goldsilvertracker.widget

import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDataFactoryTest {

    private fun price(metal: MetalType, price: Double, stale: Boolean = false) =
        MetalPrice(
            metal = metal,
            pricePerGram = price,
            currencyCode = "PKR",
            lastUpdatedEpochMillis = 123L,
            isStale = stale
        )

    @Test
    fun `formats pakistan and international separately`() {
        val pk = listOf(price(MetalType.GOLD, 1000.0), price(MetalType.SILVER, 10.0))
        val intl = listOf(price(MetalType.GOLD, 50.0), price(MetalType.SILVER, 0.5))
        val data = WidgetDataFactory.build(pk, intl, "PKR 100", "PKR 10")
        assertEquals("PKR 1000/g", data.goldPkr)
        assertEquals("PKR 10/g", data.silverPkr)
        assertEquals("USD 50.00/g", data.goldUsd) // factory formats goldUsd as USD %.2f
        assertEquals("PKR 100", data.portfolioValue)
        assertEquals("PKR 10", data.unrealizedPl)
        assertTrue(!data.stale)
    }

    @Test
    fun `missing data shows dash and stale`() {
        val data = WidgetDataFactory.build(emptyList(), emptyList(), null, null)
        assertEquals("—", data.goldPkr)
        assertEquals("—", data.portfolioValue)
        assertTrue(data.stale)
    }

    @Test
    fun `stale flag propagates`() {
        val pk = listOf(price(MetalType.GOLD, 1000.0, stale = true))
        val intl = listOf(price(MetalType.GOLD, 50.0))
        val data = WidgetDataFactory.build(pk, intl, null, null)
        assertTrue(data.stale)
    }
}