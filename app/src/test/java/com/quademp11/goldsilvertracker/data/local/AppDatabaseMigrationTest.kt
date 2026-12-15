package com.quademp11.goldsilvertracker.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Runs the version 1 to version 2 migration on a legacy database and checks that
 * the purchase row survives and the sales table is added.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppDatabaseMigrationTest {

    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var database: SupportSQLiteDatabase
    private lateinit var file: File

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        file = File.createTempFile("migration-test", ".db", context.cacheDir)
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        Unit
                })
                .build()
        )
        database = helper.writableDatabase
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `purchases` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`metal` TEXT NOT NULL, " +
                "`quantity` REAL NOT NULL, " +
                "`unit` TEXT NOT NULL, " +
                "`quantityGrams` REAL NOT NULL, " +
                "`purity` TEXT, " +
                "`customPurityPercent` REAL, " +
                "`purityFactor` REAL NOT NULL, " +
                "`fineGrams` REAL NOT NULL, " +
                "`rate` REAL NOT NULL, " +
                "`rateUnit` TEXT NOT NULL, " +
                "`currency` TEXT NOT NULL, " +
                "`totalCost` REAL NOT NULL, " +
                "`purchaseDateEpochDay` INTEGER NOT NULL, " +
                "`fees` REAL NOT NULL, " +
                "`notes` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_purchases_purchaseDateEpochDay` ON `purchases` (`purchaseDateEpochDay`)")
        database.execSQL(
            "INSERT INTO `purchases` (" +
                "`metal`, `quantity`, `unit`, `quantityGrams`, `purity`, `customPurityPercent`, " +
                "`purityFactor`, `fineGrams`, `rate`, `rateUnit`, `currency`, `totalCost`, " +
                "`purchaseDateEpochDay`, `fees`, `notes`, `createdAt`, `updatedAt`" +
                ") VALUES ('GOLD', 10.0, 'GRAM', 10.0, 'K24', NULL, 1.0, 10.0, 100.0, " +
                "'GRAM', 'PKR', 1000.0, 1000, 0.0, 'kept', 1, 1)"
        )
    }

    @After
    fun tearDown() {
        database.close()
        helper.close()
        file.delete()
    }

    @Test
    fun migrationAddsTheSalesTable() {
        AppDatabase.MIGRATION_1_2.migrate(database)

        val tables = mutableListOf<String>()
        database.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
        }

        assertTrue(tables.contains("sales"))
        assertTrue(tables.contains("purchases"))
    }

    @Test
    fun migrationKeepsEverySavedPurchase() {
        AppDatabase.MIGRATION_1_2.migrate(database)

        database.query("SELECT metal, quantityGrams, notes FROM purchases").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("GOLD", cursor.getString(0))
            assertEquals(10.0, cursor.getDouble(1), 0.0)
            assertEquals("kept", cursor.getString(2))
            assertEquals(1, cursor.count)
        }
    }

    @Test
    fun migrationAddsTheUniqueTransactionIndex() {
        AppDatabase.MIGRATION_1_2.migrate(database)

        val indexes = mutableListOf<String>()
        database.query("PRAGMA index_list(`sales`)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            val uniqueIndex = cursor.getColumnIndex("unique")
            while (cursor.moveToNext()) {
                if (cursor.getInt(uniqueIndex) == 1) {
                    indexes.add(cursor.getString(nameIndex))
                }
            }
        }

        assertTrue(indexes.contains("index_sales_transactionId"))
    }
}
