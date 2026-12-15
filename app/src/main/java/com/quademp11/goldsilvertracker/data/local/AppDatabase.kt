package com.quademp11.goldsilvertracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PurchaseEntity::class, SaleEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun purchaseDao(): PurchaseDao

    abstract fun saleDao(): SaleDao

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

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
