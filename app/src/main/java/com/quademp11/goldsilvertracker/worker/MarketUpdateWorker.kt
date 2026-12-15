package com.quademp11.goldsilvertracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.repository.ExchangeRateRepository

class MarketUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as com.quademp11.goldsilvertracker.GoldSilverApplication).container
        return try {
            val repo = container.marketPriceRepository
            repo.getPrices(Market.PAKISTAN_LOCAL)
            repo.getPrices(Market.INTERNATIONAL)
            val fx = container.exchangeRateRepository.getLatest()
            if (fx == null) {
                // not fatal; prices still updated
            }
            applicationContext
                .getSharedPreferences("market_update_prefs", Context.MODE_PRIVATE)
                .edit()
                .putLong("last_refresh_millis", System.currentTimeMillis())
                .apply()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}