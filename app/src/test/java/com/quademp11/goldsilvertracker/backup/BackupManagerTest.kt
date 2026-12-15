package com.quademp11.goldsilvertracker.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.gson.Gson
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.GoldSilverApplication
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {

    private fun container(): AppContainer {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return AppContainer(context)
    }

    @Test
    fun `create and validate backup`() {
        val manager = BackupManager(container())
        val data = manager.createBackup()
        val errors = manager.validate(data)
        assertTrue(errors.isEmpty())
        val json = manager.toJson(data)
        val parsed = manager.fromJson(json)
        assertEquals(data.schemaVersion, parsed?.schemaVersion)
    }

    @Test
    fun `invalid json returns null`() {
        val manager = BackupManager(container())
        val parsed = manager.fromJson("{not json")
        assertTrue(parsed == null)
    }

    @Test
    fun `validate catches duplicate ids`() {
        val manager = BackupManager(container())
        val data = BackupData(purchases = listOf(
            com.quademp11.goldsilvertracker.data.model.Purchase(
                id = 5,
                metal = com.quademp11.goldsilvertracker.data.model.MetalType.GOLD,
                quantity = 1.0,
                unit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
                quantityGrams = 1.0,
                purity = null,
                customPurityPercent = null,
                purityFactor = 1.0,
                fineGrams = 1.0,
                rate = 1.0,
                rateUnit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
                currency = com.quademp11.goldsilvertracker.data.model.Currency.PKR,
                totalCost = 1.0,
                purchaseDateEpochDay = 1
            ),
            com.quademp11.goldsilvertracker.data.model.Purchase(
                id = 5,
                metal = com.quademp11.goldsilvertracker.data.model.MetalType.GOLD,
                quantity = 1.0,
                unit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
                quantityGrams = 1.0,
                purity = null,
                customPurityPercent = null,
                purityFactor = 1.0,
                fineGrams = 1.0,
                rate = 1.0,
                rateUnit = com.quademp11.goldsilvertracker.data.model.WeightUnit.GRAM,
                currency = com.quademp11.goldsilvertracker.data.model.Currency.PKR,
                totalCost = 1.0,
                purchaseDateEpochDay = 1
            )
        ))
        val errors = manager.validate(data)
        assertTrue(errors.any { it.contains("Duplicate") })
    }

    @Test
    fun `restore replace and merge`() {
        val manager = BackupManager(container())
        val data = BackupData()
        val r1 = kotlinx.coroutines.runBlocking { manager.restore(data, RestoreMode.REPLACE) }
        assertTrue(r1.isSuccess)
        val r2 = kotlinx.coroutines.runBlocking { manager.restore(data, RestoreMode.MERGE) }
        assertTrue(r2.isSuccess)
    }
}
