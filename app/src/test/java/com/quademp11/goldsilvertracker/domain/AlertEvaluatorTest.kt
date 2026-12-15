package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertEvaluatorTest {

    private fun rule(type: AlertType, threshold: Double? = null, window: Int? = null) = AlertRule(
        id = 1,
        type = type,
        metal = MetalType.GOLD,
        market = AlertMarket.PAKISTAN,
        currency = Currency.PKR,
        percentThreshold = threshold,
        windowMinutes = window
    )

    @Test
    fun `target above triggers`() {
        val r = AlertRule(id = 1, type = AlertType.TARGET_ABOVE, targetPrice = 100.0)
        assertTrue(AlertEvaluator.targetTriggered(r, 120.0))
        assertFalse(AlertEvaluator.targetTriggered(r, 80.0))
    }

    @Test
    fun `target below triggers`() {
        val r = AlertRule(id = 1, type = AlertType.TARGET_BELOW, targetPrice = 100.0)
        assertTrue(AlertEvaluator.targetTriggered(r, 80.0))
        assertFalse(AlertEvaluator.targetTriggered(r, 120.0))
    }

    @Test
    fun `surge triggers with threshold`() {
        val now = 1000L * 60 * 60
        val snaps = listOf(
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 100.0, Currency.PKR, "S", now - 10 * 60 * 1000),
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 105.0, Currency.PKR, "S", now)
        )
        val r = rule(AlertType.SURGE, threshold = 3.0, window = 30)
        val pct = AlertEvaluator.surgePercent(snaps, r, now)
        assertEquals(5.0, pct!!, 0.001)
    }

    @Test
    fun `surge not triggered below threshold`() {
        val now = 1000L * 60 * 60
        val snaps = listOf(
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 100.0, Currency.PKR, "S", now - 10 * 60 * 1000),
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 101.0, Currency.PKR, "S", now)
        )
        val r = rule(AlertType.SURGE, threshold = 3.0, window = 30)
        assertNull(AlertEvaluator.surgePercent(snaps, r, now))
    }

    @Test
    fun `crash triggers`() {
        val now = 1000L * 60 * 60
        val snaps = listOf(
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 100.0, Currency.PKR, "S", now - 10 * 60 * 1000),
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 95.0, Currency.PKR, "S", now)
        )
        val r = rule(AlertType.CRASH, threshold = 3.0, window = 30)
        val pct = AlertEvaluator.surgePercent(snaps, r, now)
        assertTrue(pct!! < 0)
    }

    @Test
    fun `missing snapshots returns null`() {
        val r = rule(AlertType.SURGE, threshold = 3.0, window = 30)
        assertNull(AlertEvaluator.surgePercent(emptyList(), r, System.currentTimeMillis()))
    }

    @Test
    fun `stale data rejected by window`() {
        val now = 1000L * 60 * 60
        val snaps = listOf(
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 100.0, Currency.PKR, "S", now - 60 * 60 * 1000),
            PriceSnapshot(AlertMarket.PAKISTAN, MetalType.GOLD, 105.0, Currency.PKR, "S", now - 59 * 60 * 1000)
        )
        val r = rule(AlertType.SURGE, threshold = 3.0, window = 15)
        // latest too old relative to now
        assertNull(AlertEvaluator.surgePercent(snaps, r, now))
    }

    @Test
    fun `market separation`() {
        val now = 1000L * 60 * 60
        val snaps = listOf(
            PriceSnapshot(AlertMarket.INTERNATIONAL, MetalType.GOLD, 100.0, Currency.USD, "G", now - 10 * 60 * 1000),
            PriceSnapshot(AlertMarket.INTERNATIONAL, MetalType.GOLD, 105.0, Currency.USD, "G", now)
        )
        val r = AlertRule(id = 1, type = AlertType.SURGE, metal = MetalType.GOLD, market = AlertMarket.PAKISTAN, percentThreshold = 3.0, windowMinutes = 30)
        assertNull(AlertEvaluator.surgePercent(snaps, r, now))
    }

    @Test
    fun `portfolio triggered`() {
        val r = AlertRule(id = 1, type = AlertType.PORTFOLIO_PL_AMOUNT, targetPrice = 100.0)
        assertTrue(AlertEvaluator.portfolioTriggered(r, 150.0, null))
        assertFalse(AlertEvaluator.portfolioTriggered(r, 50.0, null))
    }

    @Test
    fun `cooldown`() {
        val now = 1000L
        assertTrue(AlertEvaluator.inCooldown(now - 1000, 10, now))
        assertFalse(AlertEvaluator.inCooldown(now - 20 * 60 * 1000, 10, now))
    }
}
