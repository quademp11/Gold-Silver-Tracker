package com.quademp11.goldsilvertracker.testing

import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.repository.PurchaseRepository
import com.quademp11.goldsilvertracker.data.repository.SaleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory purchase store for ViewModel tests. */
class FakePurchaseRepository(
    initial: List<Purchase> = emptyList()
) : PurchaseRepository {

    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observePurchases(): Flow<List<Purchase>> = state

    override fun observePurchase(id: Long): Flow<Purchase?> =
        state.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getPurchase(id: Long): Purchase? =
        state.value.firstOrNull { it.id == id }

    override suspend fun add(purchase: Purchase): Long {
        val id = nextId++
        state.value = state.value + purchase.copy(id = id)
        return id
    }

    override suspend fun update(purchase: Purchase) {
        state.value = state.value.map { if (it.id == purchase.id) purchase else it }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}

/** In-memory sale store for ViewModel tests. */
class FakeSaleRepository(
    initial: List<Sale> = emptyList()
) : SaleRepository {

    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeSales(): Flow<List<Sale>> = state

    override fun observeSale(id: Long): Flow<Sale?> =
        state.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getSale(id: Long): Sale? = state.value.firstOrNull { it.id == id }

    override suspend fun add(sale: Sale): Long {
        val id = nextId++
        state.value = state.value + sale.copy(id = id)
        return id
    }

    override suspend fun update(sale: Sale) {
        state.value = state.value.map { if (it.id == sale.id) sale else it }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}

/** Test data shared by the sale tests. */
object SaleTestData {

    fun purchase(
        id: Long = 0,
        metal: com.quademp11.goldsilvertracker.data.model.MetalType =
            com.quademp11.goldsilvertracker.data.model.MetalType.GOLD,
        grams: Double = 10.0,
        purity: com.quademp11.goldsilvertracker.data.model.GoldPurity? =
            com.quademp11.goldsilvertracker.data.model.GoldPurity.K24,
        customPurityPercent: Double? = null,
        purityFactor: Double = 1.0
    ) = Purchase(
        id = id,
        metal = metal,
        quantity = grams,
        unit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
        quantityGrams = grams,
        purity = purity,
        customPurityPercent = customPurityPercent,
        purityFactor = purityFactor,
        fineGrams = grams * purityFactor,
        rate = 1.0,
        rateUnit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
        currency = com.quademp11.goldsilvertracker.data.model.Currency.PKR,
        totalCost = grams,
        purchaseDateEpochDay = 1_000L
    )

    fun sale(
        id: Long = 0,
        transactionId: String = "sale-$id",
        metal: com.quademp11.goldsilvertracker.data.model.MetalType =
            com.quademp11.goldsilvertracker.data.model.MetalType.GOLD,
        grams: Double = 5.0,
        purity: com.quademp11.goldsilvertracker.data.model.GoldPurity? =
            com.quademp11.goldsilvertracker.data.model.GoldPurity.K24,
        customPurityPercent: Double? = null,
        purityFactor: Double = 1.0
    ) = Sale(
        id = id,
        transactionId = transactionId,
        metal = metal,
        quantity = grams,
        unit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
        quantityGrams = grams,
        purity = purity,
        customPurityPercent = customPurityPercent,
        purityFactor = purityFactor,
        fineGrams = grams * purityFactor,
        rate = 1.0,
        rateUnit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
        currency = com.quademp11.goldsilvertracker.data.model.Currency.PKR,
        grossAmount = grams,
        fees = 0.0,
        netAmount = grams,
        saleDateEpochDay = 2_000L
    )
}
