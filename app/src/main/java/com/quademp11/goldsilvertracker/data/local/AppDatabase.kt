package com.quademp11.goldsilvertracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PurchaseEntity::class, SaleEntity::class, MarketPriceEntity::class, MarketPriceSnapshotEntity::class],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun purchaseDao(): PurchaseDao

    abstract fun saleDao(): SaleDao

    abstract fun marketPriceDao(): MarketPriceDao

    abstract fun marketPriceSnapshotDao(): MarketPriceSnapshotDao

    companion object {
        const val DATABASE_NAME = "gold_silver_tracker.db"

        /**
         * Adds the sales table. The purchases table and every saved purchase
         * record stay exactly as they were.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sales` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`transactionId` TEXT NOT NULL, " +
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
                        "`grossAmount` REAL NOT NULL, " +
                        "`fees` REAL NOT NULL, " +
                        "`netAmount` REAL NOT NULL, " +
                        "`saleDateEpochDay` INTEGER NOT NULL, " +
                        "`notes` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_sales_transactionId` " +
                        "ON `sales` (`transactionId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_sales_saleDateEpochDay` " +
                        "ON `sales` (`saleDateEpochDay`)"
                )
            }
        }

        /**
         * Adds the market price cache and snapshot tables. Existing purchases
         * and sales are left untouched.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `market_prices` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`market` TEXT NOT NULL, " +
                        "`metal` TEXT NOT NULL, " +
                        "`pricePerGram` REAL, " +
                        "`pricePerTola` REAL, " +
                        "`dailyChangePercent` REAL, " +
                        "`lastUpdatedEpochMillis` INTEGER, " +
                        "`currencyCode` TEXT, " +
                        "`source` TEXT, " +
                        "`isStale` INTEGER NOT NULL, " +
                        "`delayedMinutes` INTEGER, " +
                        "`cachedAtEpochMillis` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_market_prices_market` " +
                        "ON `market_prices` (`market`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_market_prices_metal` " +
                        "ON `market_prices` (`metal`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `market_price_snapshots` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`market` TEXT NOT NULL, " +
                        "`metal` TEXT NOT NULL, " +
                        "`pricePerGram` REAL, " +
                        "`pricePerTola` REAL, " +
                        "`currencyCode` TEXT, " +
                        "`source` TEXT, " +
                        "`recordedAtEpochMillis` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_market` " +
                        "ON `market_price_snapshots` (`market`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_metal` " +
                        "ON `market_price_snapshots` (`metal`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_recordedAtEpochMillis` " +
                        "ON `market_price_snapshots` (`recordedAtEpochMillis`)"
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
