package com.quademp11.goldsilvertracker.ui.purchase

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.testing.FakePurchaseRepository
import com.quademp11.goldsilvertracker.testing.FakeSaleRepository
import com.quademp11.goldsilvertracker.testing.SaleTestData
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
class PurchaseFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun purchase(
        id: Long = 1L,
        grams: Double = 10.0,
        rate: Double = 100.0,
        fees: Double = 0.0,
        date: Long = 10_000L,
        notes: String = "first"
    ) = Purchase(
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
        totalCost = grams * rate + fees,
        purchaseDateEpochDay = date,
        fees = fees,
        notes = notes,
        createdAt = 111L,
        updatedAt = 111L
    )

    @Test
    fun `an existing purchase loads all fields into the form`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(
            listOf(purchase(grams = 10.0, rate = 250.0, fees = 15.0, date = 10_000L, notes = "ring"))
        )
        val viewModel = PurchaseFormViewModel(purchases, FakeSaleRepository(), purchaseId = 1L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditMode)
        assertFalse(state.isLoading)
        assertFalse(state.notFound)
        assertEquals("10", state.quantity)
        assertEquals("250", state.rate)
        assertEquals("15", state.fees)
        assertEquals(10_000L, state.purchaseDateEpochDay)
        assertEquals("ring", state.notes)
        assertEquals(Currency.PKR, state.currency)
    }

    @Test
    fun `editing quantity updates the same record and preserves id and createdAt`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(grams = 10.0)))
        val viewModel = PurchaseFormViewModel(purchases, FakeSaleRepository(), purchaseId = 1L)
        advanceUntilIdle()

        viewModel.onFieldChange(PurchaseFormField.QUANTITY, "12")
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val saved = purchases.observePurchases().first()
        assertEquals(1, saved.size)
        assertEquals(1L, saved[0].id)
        assertEquals(12.0, saved[0].quantity, 0.0)
        assertEquals(12.0, saved[0].quantityGrams, 0.0)
        assertEquals(111L, saved[0].createdAt)
    }

    @Test
    fun `editing rate updates the total cost`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(grams = 10.0, rate = 100.0)))
        val viewModel = PurchaseFormViewModel(purchases, FakeSaleRepository(), purchaseId = 1L)
        advanceUntilIdle()

        viewModel.onFieldChange(PurchaseFormField.RATE, "150")
        viewModel.save()
        advanceUntilIdle()

        val saved = purchases.observePurchases().first().single()
        assertEquals(150.0, saved.rate, 0.0)
        assertEquals(1500.0, saved.totalCost, 0.0)
        assertEquals(1L, saved.id)
    }

    @Test
    fun `editing fees updates the total cost`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(grams = 10.0, rate = 100.0, fees = 0.0)))
        val viewModel = PurchaseFormViewModel(purchases, FakeSaleRepository(), purchaseId = 1L)
        advanceUntilIdle()

        viewModel.onFieldChange(PurchaseFormField.FEES, "25")
        viewModel.save()
        advanceUntilIdle()

        val saved = purchases.observePurchases().first().single()
        assertEquals(25.0, saved.fees, 0.0)
        assertEquals(1025.0, saved.totalCost, 0.0)
        assertEquals(1, purchases.observePurchases().first().size)
    }

    @Test
    fun `editing purchase date updates the same record`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(date = 10_000L)))
        val viewModel = PurchaseFormViewModel(purchases, FakeSaleRepository(), purchaseId = 1L)
        advanceUntilIdle()

        viewModel.onDateChange(12_345L)
        viewModel.save()
        advanceUntilIdle()

        val saved = purchases.observePurchases().first().single()
        assertEquals(12_345L, saved.purchaseDateEpochDay)
        assertEquals(1, purchases.observePurchases().first().size)
    }

    @Test
    fun `deleting an unused purchase removes only that purchase`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(
            listOf(purchase(id = 1L, grams = 10.0), purchase(id = 2L, grams = 20.0))
        )
        val viewModel = PurchaseFormViewModel(purchases, FakeSaleRepository(), purchaseId = 1L)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isDeleted)
        val remaining = purchases.observePurchases().first()
        assertEquals(1, remaining.size)
        assertEquals(2L, remaining[0].id)
    }

    @Test
    fun `deleting a purchase with related sales is blocked and keeps the record`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(id = 1L, grams = 10.0)))
        val sales = FakeSaleRepository(listOf(SaleTestData.sale(id = 1L, grams = 5.0)))
        val viewModel = PurchaseFormViewModel(purchases, sales, purchaseId = 1L)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.deleteBlocked)
        assertFalse(viewModel.uiState.value.isDeleted)
        assertEquals(1, purchases.observePurchases().first().size)
        assertEquals(1, sales.observeSales().first().size)
    }

    @Test
    fun `saving a quantity below sold grams is blocked`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(purchase(id = 1L, grams = 10.0)))
        val sales = FakeSaleRepository(listOf(SaleTestData.sale(id = 1L, grams = 8.0)))
        val viewModel = PurchaseFormViewModel(purchases, sales, purchaseId = 1L)
        advanceUntilIdle()

        viewModel.onFieldChange(PurchaseFormField.QUANTITY, "5")
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveBlocked)
        assertFalse(viewModel.uiState.value.isSaved)
        assertEquals(10.0, purchases.observePurchases().first().single().quantityGrams, 0.0)
    }

    @Test
    fun `a missing purchase shows the not found state`() = runTest(dispatcher) {
        val viewModel = PurchaseFormViewModel(
            FakePurchaseRepository(),
            FakeSaleRepository(),
            purchaseId = 99L
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notFound)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
