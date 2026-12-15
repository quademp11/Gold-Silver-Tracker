package com.quademp11.goldsilvertracker.ui.sale

import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.domain.SaleError
import com.quademp11.goldsilvertracker.domain.SaleField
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
class SaleFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a valid sale is saved with a unique transaction id`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository()
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 0L)
        advanceUntilIdle()

        assertEquals(10.0, viewModel.uiState.value.availableGrams, 0.0)

        viewModel.onFieldChange(SaleFormField.QUANTITY, "4")
        viewModel.onFieldChange(SaleFormField.RATE, "250")
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val saved = sales.observeSales().first()
        assertEquals(1, saved.size)
        assertEquals(4.0, saved[0].quantityGrams, 0.0)
        assertEquals(1000.0, saved[0].netAmount, 0.0)
        assertTrue(saved[0].transactionId.isNotBlank())
    }

    @Test
    fun `selling more than the holdings is blocked and nothing is saved`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository()
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 0L)
        advanceUntilIdle()

        viewModel.onFieldChange(SaleFormField.QUANTITY, "11")
        viewModel.onFieldChange(SaleFormField.RATE, "100")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(
            SaleError.EXCEEDS_HOLDINGS,
            viewModel.uiState.value.errors[SaleField.QUANTITY]
        )
        assertFalse(viewModel.uiState.value.isSaved)
        assertTrue(sales.observeSales().first().isEmpty())
    }

    @Test
    fun `a partial sale lowers the available grams`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository()
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 0L)
        advanceUntilIdle()

        viewModel.onFieldChange(SaleFormField.QUANTITY, "4")
        viewModel.onFieldChange(SaleFormField.RATE, "100")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(6.0, viewModel.uiState.value.availableGrams, 0.0)
    }

    @Test
    fun `switching metal shows the available grams for that metal`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(
            listOf(
                SaleTestData.purchase(grams = 10.0),
                SaleTestData.purchase(metal = MetalType.SILVER, grams = 200.0, purity = null)
            )
        )
        val viewModel = SaleFormViewModel(purchases, FakeSaleRepository(), saleId = 0L)
        advanceUntilIdle()

        assertEquals(10.0, viewModel.uiState.value.availableGrams, 0.0)

        viewModel.onMetalChange(MetalType.SILVER)
        advanceUntilIdle()

        assertEquals(200.0, viewModel.uiState.value.availableGrams, 0.0)
    }

    @Test
    fun `editing a sale does not count that sale against itself`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository(
            listOf(SaleTestData.sale(id = 1L, transactionId = "tx-1", grams = 10.0))
        )
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 1L)
        advanceUntilIdle()

        assertEquals(10.0, viewModel.uiState.value.availableGrams, 0.0)
        assertEquals("10", viewModel.uiState.value.quantity)

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val saved = sales.observeSales().first()
        assertEquals(1, saved.size)
        assertEquals(10.0, saved[0].quantityGrams, 0.0)
        assertEquals("tx-1", saved[0].transactionId)
    }

    @Test
    fun `editing a sale keeps the other sales in the available grams`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository(
            listOf(
                SaleTestData.sale(id = 1L, transactionId = "tx-1", grams = 4.0),
                SaleTestData.sale(id = 2L, transactionId = "tx-2", grams = 3.0)
            )
        )
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 1L)
        advanceUntilIdle()

        assertEquals(7.0, viewModel.uiState.value.availableGrams, 0.0)
    }

    @Test
    fun `an existing sale loads into the form`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository(
            listOf(SaleTestData.sale(id = 1L, transactionId = "tx-1", grams = 5.0))
        )
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 1L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditMode)
        assertFalse(state.isLoading)
        assertFalse(state.notFound)
        assertEquals("5", state.quantity)
        assertEquals("1", state.rate)
    }

    @Test
    fun `a missing sale shows the not found state`() = runTest(dispatcher) {
        val viewModel = SaleFormViewModel(
            FakePurchaseRepository(listOf(SaleTestData.purchase())),
            FakeSaleRepository(),
            saleId = 99L
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notFound)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `deleting a sale removes only that sale`() = runTest(dispatcher) {
        val purchases = FakePurchaseRepository(listOf(SaleTestData.purchase(grams = 10.0)))
        val sales = FakeSaleRepository(
            listOf(
                SaleTestData.sale(id = 1L, transactionId = "tx-1", grams = 2.0),
                SaleTestData.sale(id = 2L, transactionId = "tx-2", grams = 3.0)
            )
        )
        val viewModel = SaleFormViewModel(purchases, sales, saleId = 1L)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val remaining = sales.observeSales().first()
        assertEquals(1, remaining.size)
        assertEquals("tx-2", remaining[0].transactionId)
        assertEquals(1, purchases.observePurchases().first().size)
    }
}
