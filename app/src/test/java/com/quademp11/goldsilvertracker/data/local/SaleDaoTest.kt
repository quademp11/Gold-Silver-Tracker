package com.quademp11.goldsilvertracker.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SaleDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: SaleDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.saleDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(
        transactionId: String = "tx-1",
        metal: String = "GOLD",
        grams: Double = 5.0,
        date: Long = 20_000L,
        notes: String = "",
        net: Double = 500.0
    ) = SaleEntity(
        transactionId = transactionId,
        metal = metal,
        quantity = grams,
        unit = "GRAM",
        quantityGrams = grams,
        purity = if (metal == "GOLD") "K24" else null,
        customPurityPercent = null,
        purityFactor = 1.0,
        fineGrams = grams,
        rate = 100.0,
        rateUnit = "GRAM",
        currency = "PKR",
        grossAmount = grams * 100.0,
        fees = 0.0,
        netAmount = net,
        saleDateEpochDay = date,
        notes = notes,
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test
    fun insertAndReadOneSale() = runBlocking {
        val id = dao.insert(entity())

        val saved = dao.getById(id)
        assertNotNull(saved)
        assertEquals("tx-1", saved!!.transactionId)
        assertEquals(5.0, saved.quantityGrams, 0.0)
        assertEquals(1, dao.count())
    }

    @Test
    fun salesAreSortedNewestFirst() = runBlocking {
        dao.insert(entity(transactionId = "a", grams = 1.0, date = 10_000L))
        dao.insert(entity(transactionId = "b", grams = 2.0, date = 30_000L))
        dao.insert(entity(transactionId = "c", grams = 3.0, date = 20_000L))

        val all = dao.observeAll().first()

        assertEquals(listOf(2.0, 3.0, 1.0), all.map { it.quantityGrams })
    }

    @Test
    fun updateChangesTheSameRecordAndKeepsTheTransactionId() = runBlocking {
        val id = dao.insert(entity(notes = "first"))

        val saved = dao.getById(id)!!
        dao.update(saved.copy(notes = "second", netAmount = 750.0))

        val updated = dao.getById(id)!!
        assertEquals("second", updated.notes)
        assertEquals(750.0, updated.netAmount, 0.0)
        assertEquals("tx-1", updated.transactionId)
        assertEquals(1, dao.count())
    }

    @Test
    fun deleteRemovesOnlyOneSale() = runBlocking {
        val first = dao.insert(entity(transactionId = "a", grams = 1.0))
        val second = dao.insert(entity(transactionId = "b", grams = 2.0))

        dao.deleteById(first)

        assertNull(dao.getById(first))
        assertNotNull(dao.getById(second))
        assertEquals(1, dao.count())
    }

    @Test
    fun transactionIdsAreUnique() = runBlocking {
        dao.insert(entity(transactionId = "same"))

        val duplicate = runCatching { dao.insert(entity(transactionId = "same")) }

        assertTrue(duplicate.isFailure)
        assertEquals(1, dao.count())
    }

    @Test
    fun salesAndPurchasesStayInSeparateTables() = runBlocking {
        dao.insert(entity())
        database.purchaseDao().insert(
            PurchaseEntity(
                metal = "GOLD",
                quantity = 10.0,
                unit = "GRAM",
                quantityGrams = 10.0,
                purity = "K24",
                customPurityPercent = null,
                purityFactor = 1.0,
                fineGrams = 10.0,
                rate = 100.0,
                rateUnit = "GRAM",
                currency = "PKR",
                totalCost = 1000.0,
                purchaseDateEpochDay = 1_000L,
                fees = 0.0,
                notes = "",
                createdAt = 1L,
                updatedAt = 1L
            )
        )

        assertEquals(1, dao.count())
        assertEquals(1, database.purchaseDao().count())
    }

    @Test
    fun findByTransactionIdReturnsTheSale() = runBlocking {
        dao.insert(entity(transactionId = "find-me"))

        val found = dao.getByTransactionId("find-me")

        assertNotNull(found)
        assertEquals("find-me", found!!.transactionId)
        assertNull(dao.getByTransactionId("missing"))
    }
}
