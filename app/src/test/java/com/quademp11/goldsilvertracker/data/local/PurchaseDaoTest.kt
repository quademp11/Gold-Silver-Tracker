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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PurchaseDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: PurchaseDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.purchaseDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(
        metal: String = "GOLD",
        grams: Double = 10.0,
        date: Long = 20_000L,
        cost: Double = 1000.0,
        notes: String = ""
    ) = PurchaseEntity(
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
        totalCost = cost,
        purchaseDateEpochDay = date,
        fees = 0.0,
        notes = notes,
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test
    fun insertAndReadOnePurchase() = runBlocking {
        val id = dao.insert(entity())

        val saved = dao.getById(id)
        assertNotNull(saved)
        assertEquals(10.0, saved!!.quantityGrams, 0.0)
        assertEquals(1, dao.count())
    }

    @Test
    fun purchasesAreSortedNewestFirst() = runBlocking {
        dao.insert(entity(grams = 1.0, date = 10_000L))
        dao.insert(entity(grams = 2.0, date = 30_000L))
        dao.insert(entity(grams = 3.0, date = 20_000L))

        val all = dao.observeAll().first()

        assertEquals(listOf(2.0, 3.0, 1.0), all.map { it.quantityGrams })
    }

    @Test
    fun updateChangesTheSameRecord() = runBlocking {
        val id = dao.insert(entity(notes = "first"))

        val saved = dao.getById(id)!!
        dao.update(saved.copy(notes = "second", totalCost = 1500.0))

        val updated = dao.getById(id)!!
        assertEquals("second", updated.notes)
        assertEquals(1500.0, updated.totalCost, 0.0)
        assertEquals(1, dao.count())
    }

    @Test
    fun deleteRemovesOnlyOneRecord() = runBlocking {
        val first = dao.insert(entity(grams = 1.0))
        val second = dao.insert(entity(grams = 2.0))

        dao.deleteById(first)

        assertNull(dao.getById(first))
        assertNotNull(dao.getById(second))
        assertEquals(1, dao.count())
    }

    @Test
    fun observeByIdEmitsTheStoredPurchase() = runBlocking {
        val id = dao.insert(entity(metal = "SILVER", grams = 50.0))
        val saved = dao.observeById(id).first()

        assertNotNull(saved)
        assertEquals("SILVER", saved!!.metal)
        assertEquals(50.0, saved.quantityGrams, 0.0)
    }
}
