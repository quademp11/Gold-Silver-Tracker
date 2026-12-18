package com.quademp11.goldsilvertracker

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.quademp11.goldsilvertracker.data.local.AppDatabase
import com.quademp11.goldsilvertracker.data.repository.AlertRepository
import com.quademp11.goldsilvertracker.data.repository.ExchangeRateRepository
import com.quademp11.goldsilvertracker.data.repository.MetalPriceRepository
import com.quademp11.goldsilvertracker.data.repository.PortfolioRepository
import com.quademp11.goldsilvertracker.data.repository.RoomAlertRepository
import com.quademp11.goldsilvertracker.data.repository.RoomMarketPriceRepository
import com.quademp11.goldsilvertracker.data.remote.NetworkConnectivity
import com.quademp11.goldsilvertracker.data.repository.PurchaseRepository
import com.quademp11.goldsilvertracker.data.repository.RoomPortfolioRepository
import com.quademp11.goldsilvertracker.data.repository.RoomPurchaseRepository
import com.quademp11.goldsilvertracker.data.repository.RoomSaleRepository
import com.quademp11.goldsilvertracker.data.repository.SaleRepository

/** Holds the database and repositories for the whole app. */
class AppContainer(val applicationContext: Context) {

    val database: AppDatabase by lazy { AppDatabase.getInstance(applicationContext) }

    val purchaseRepository: PurchaseRepository by lazy {
        RoomPurchaseRepository(database.purchaseDao())
    }

    val saleRepository: SaleRepository by lazy {
        RoomSaleRepository(database.saleDao())
    }

    val portfolioRepository: PortfolioRepository by lazy {
        RoomPortfolioRepository(purchaseRepository, saleRepository)
    }

    val marketPriceRepository: MetalPriceRepository by lazy {
        RoomMarketPriceRepository(
            database.marketPriceDao(),
            database.marketPriceSnapshotDao(),
            isOnline = { NetworkConnectivity.isOnline(applicationContext) }
        )
    }

    val exchangeRateRepository: ExchangeRateRepository by lazy {
        marketPriceRepository as ExchangeRateRepository
    }

    val alertRepository: AlertRepository by lazy {
        RoomAlertRepository(database.alertRuleDao(), database.alertHistoryDao())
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
