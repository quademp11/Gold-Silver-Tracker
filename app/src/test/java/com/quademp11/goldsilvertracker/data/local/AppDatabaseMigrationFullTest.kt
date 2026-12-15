package com.quademp11.goldsilvertracker.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppDatabaseMigrationFullTest {

    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var database: SupportSQLiteDatabase
    private lateinit var file: File

    private fun createHelper(version: Int) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        file = File.createTempFile("migration-full", ".db", context.cacheDir)
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        database = helper.writableDatabase
    }

    @After
    fun tearDown() {
        database.close()
        helper.close()
        file.delete()
    }

    @Test
    fun migration2To3AddsMarketTables() {
        createHelper(2)
        database.execSQL("CREATE TABLE IF NOT EXISTS `purchases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `metal` TEXT NOT NULL, `quantity` REAL NOT NULL, `unit` TEXT NOT NULL, `quantityGrams` REAL NOT NULL, `purity` TEXT, `customPurityPercent` REAL, `purityFactor` REAL NOT NULL, `fineGrams` REAL NOT NULL, `rate` REAL NOT NULL, `rateUnit` TEXT NOT NULL, `currency` TEXT NOT NULL, `totalCost` REAL NOT NULL, `purchaseDateEpochDay` INTEGER NOT NULL, `fees` REAL NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
        database.execSQL("CREATE TABLE IF NOT EXISTS `sales` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `transactionId` TEXT NOT NULL, `metal` TEXT NOT NULL, `quantity` REAL NOT NULL, `unit` TEXT NOT NULL, `quantityGrams` REAL NOT NULL, `purity` TEXT, `customPurityPercent` REAL, `purityFactor` REAL NOT NULL, `fineGrams` REAL NOT NULL, `rate` REAL NOT NULL, `rateUnit` TEXT NOT NULL, `currency` TEXT NOT NULL, `grossAmount` REAL NOT NULL, `fees` REAL NOT NULL, `netAmount` REAL NOT NULL, `saleDateEpochDay` INTEGER NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
        database.version = 2

        AppDatabase.MIGRATION_2_3.migrate(database)

        val tables = mutableListOf<String>()
        database.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue(tables.contains("market_prices"))
        assertTrue(tables.contains("market_price_snapshots"))
        assertTrue(tables.contains("purchases"))
        assertTrue(tables.contains("sales"))
    }

    @Test
    fun migration3To4AddsAlertTables() {
        createHelper(3)
        database.execSQL("CREATE TABLE IF NOT EXISTS `purchases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `metal` TEXT NOT NULL, `quantity` REAL NOT NULL, `unit` TEXT NOT NULL, `quantityGrams` REAL NOT NULL, `purity` TEXT, `customPurityPercent` REAL, `purityFactor` REAL NOT NULL, `fineGrams` REAL NOT NULL, `rate` REAL NOT NULL, `rateUnit` TEXT NOT NULL, `currency` TEXT NOT NULL, `totalCost` REAL NOT NULL, `purchaseDateEpochDay` INTEGER NOT NULL, `fees` REAL NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
        database.version = 3

        AppDatabase.MIGRATION_3_4.migrate(database)

        val tables = mutableListOf<String>()
        database.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue(tables.contains("alert_rules"))
        assertTrue(tables.contains("alert_history"))
    }
}
