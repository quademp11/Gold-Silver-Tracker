package com.quademp11.goldsilvertracker.ui.purchase

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.data.repository.RoomPortfolioRepository
import com.quademp11.goldsilvertracker.domain.FinancialCalculator
import com.quademp11.goldsilvertracker.testing.FakePurchaseRepository
import com.quademp11.goldsilvertracker.testing.FakeSaleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PurchaseEditDeleteIntegrationTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun purchase(id: Long, grams: Double, rate: Double, date: Long = 1_000L) = Purchase(
        id = id,
        metal = MetalType.GOLD,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = GoldPurity.K24,
        customPurityPercent = null,
        purityFactor = 1.0,
        fineGrams = grams,
        rate = rate,
        rateUnit = WeightUnit.GRAM,
        currency = Currency.PKR,
        totalCost = grams * rate,
        purchaseDateEpochDay = date,
        fees = 0.0,
        notes = "",
        createdAt = 10L,
        updatedAt = 10L
    )

    private fun sale(id: Long, grams: Double, rate: Double, date: Long = 2_000L) = Sale(
        id = id,
        transactionId = "tx-$id",
        metal = MetalType.GOLD,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = GoldPurity.K24,
        customPurityPercent = null,
        purityFactor = 1.0,
        fineGrams = grams,
        rate = rate,
        rateUnit = WeightUnit.GRAM,
        currency = Currency.PKR,
        grossAmount = grams * rate,
        fees = 0.0,
        netAmount = grams * rate,
        saleDateEpochDay = date,
        notes = "",
        createdAt = 20L,
        updatedAt = 20L
    )

    @Test
    fun `editing and deleting a purchase recalculates holdings and weighted average cost`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(
            listOf(purchase(id = 1, grams = 10.0, rate = 100.0), purchase(id = 2, grams = 10.0, rate = 200.0))
        )
        val sales = FakeSaleRepository()
        val portfolio = RoomPortfolioRepository(purchases, sales)
        val viewModel = PurchaseFormViewModel(purchases, sales, purchaseId = 1L)
        advanceUntilIdle()

        // Initial: 20 g, cost 3000, average 150 per gram.
        assertEquals(20.0, portfolio.observeSummary().first()!!.goldGrams, 0.0)
        assertEquals(150.0, portfolio.observeFinancialSummary().first()!!.metals.single().weightedAveragePurchaseRate!!, 0.0)

        // Edit purchase 1 from 10 g to 20 g at rate 100 -> 30 g, cost 4000, average 133.333...
        viewModel.onFieldChange(PurchaseFormField.QUANTITY, "20")
        viewModel.save()
        advanceUntilIdle()
        val afterEdit = portfolio.observeFinancialSummary().first()!!
        assertEquals(30.0, portfolio.observeSummary().first()!!.goldGrams, 0.0)
        assertEquals(4000.0, afterEdit.metals.single().totalInvestment, 0.0)
        assertEquals(4000.0 / 30.0, afterEdit.metals.single().weightedAveragePurchaseRate!!, 0.001)

        // Delete unused purchase 2 -> 20 g, cost 2000, average 100.
        val deleteVm = PurchaseFormViewModel(purchases, sales, purchaseId = 2L)
        advanceUntilIdle()
        deleteVm.delete()
        advanceUntilIdle()
        val afterDelete = portfolio.observeFinancialSummary().first()!!
        assertEquals(20.0, portfolio.observeSummary().first()!!.goldGrams, 0.0)
        assertEquals(2000.0, afterDelete.metals.single().totalInvestment, 0.0)
        assertEquals(100.0, afterDelete.metals.single().weightedAveragePurchaseRate!!, 0.0)
    }

    @Test
    fun `blocked delete keeps sales and realized profit unchanged`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(id = 1, grams = 10.0, rate = 100.0)))
        val sales = FakeSaleRepository(listOf(sale(id = 1, grams = 4.0, rate = 150.0)))
        val viewModel = PurchaseFormViewModel(purchases, sales, purchaseId = 1L)
        advanceUntilIdle()

        val before = FinancialCalculator.calculate(
            purchases.observePurchases().first(),
            sales.observeSales().first()
        )

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.deleteBlocked)
        val after = FinancialCalculator.calculate(
            purchases.observePurchases().first(),
            sales.observeSales().first()
        )
        assertEquals(1, purchases.observePurchases().first().size)
        assertEquals(1, sales.observeSales().first().size)
        assertEquals("tx-1", sales.observeSales().first().single().transactionId)
        assertEquals(before.metals.single().realizedProfitLoss, after.metals.single().realizedProfitLoss, 0.0)
        assertEquals(6.0, after.metals.single().remainingGrams, 0.0)
    }

    @Test
    fun `editing rate recalculates realized profit without touching the sale`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(id = 1, grams = 10.0, rate = 100.0)))
        val sales = FakeSaleRepository(listOf(sale(id = 1, grams = 4.0, rate = 150.0)))
        val viewModel = PurchaseFormViewModel(purchases, sales, purchaseId = 1L)
        advanceUntilIdle()

        viewModel.onFieldChange(PurchaseFormField.RATE, "200")
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val savedSale = sales.observeSales().first().single()
        assertEquals(1, sales.observeSales().first().size)
        assertEquals("tx-1", savedSale.transactionId)
        assertEquals(600.0, savedSale.netAmount, 0.0)

        val summary = FinancialCalculator.calculate(
            purchases.observePurchases().first(),
            sales.observeSales().first()
        )
        val gold = summary.metals.single()
        // Sale: 4 g * 150 = 600. Cost basis: 4 g * 200 = 800. Realized loss = -200.
        assertEquals(-200.0, gold.realizedProfitLoss, 0.001)
        assertEquals(1200.0, gold.remainingCostBasis, 0.001)
    }

    @Test
    fun `detail view model deletes an unused purchase and blocks an unsafe delete`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(
            listOf(purchase(id = 1, grams = 10.0, rate = 100.0), purchase(id = 2, grams = 2.0, rate = 100.0))
        )
        val sales = FakeSaleRepository(listOf(sale(id = 1, grams = 4.0, rate = 150.0)))

        val blockedVm = PurchaseDetailViewModel(purchases, sales, purchaseId = 1L)
        advanceUntilIdle()
        blockedVm.delete()
        advanceUntilIdle()
        assertTrue(blockedVm.uiState.value.deleteBlocked)
        assertFalse(blockedVm.uiState.value.isDeleted)
        assertEquals(2, purchases.observePurchases().first().size)

        val unusedVm = PurchaseDetailViewModel(purchases, sales, purchaseId = 2L)
        advanceUntilIdle()
        unusedVm.delete()
        advanceUntilIdle()
        assertTrue(unusedVm.uiState.value.isDeleted)
        assertEquals(1, purchases.observePurchases().first().size)
        assertEquals(1L, purchases.observePurchases().first().single().id)
    }
}
