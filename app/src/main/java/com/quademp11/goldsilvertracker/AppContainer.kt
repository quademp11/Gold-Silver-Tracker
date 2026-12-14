package com.quademp11.goldsilvertracker

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.quademp11.goldsilvertracker.data.local.AppDatabase
import com.quademp11.goldsilvertracker.data.repository.PortfolioRepository
import com.quademp11.goldsilvertracker.data.repository.PurchaseRepository
import com.quademp11.goldsilvertracker.data.repository.RoomPortfolioRepository
import com.quademp11.goldsilvertracker.data.repository.RoomPurchaseRepository

/** Holds the database and repositories for the whole app. */
class AppContainer(context: Context) {

    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val purchaseRepository: PurchaseRepository by lazy {
        RoomPurchaseRepository(database.purchaseDao())
    }

    val portfolioRepository: PortfolioRepository by lazy {
        RoomPortfolioRepository(purchaseRepository)
    }
}

class GoldSilverApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

@Composable
fun rememberAppContainer(): AppContainer {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as GoldSilverApplication).container
    }
}
