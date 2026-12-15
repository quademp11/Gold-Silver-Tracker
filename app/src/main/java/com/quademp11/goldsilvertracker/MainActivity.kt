package com.quademp11.goldsilvertracker

import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.quademp11.goldsilvertracker.ui.theme.GoldSilverTrackerTheme
import com.quademp11.goldsilvertracker.worker.MarketUpdateScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        MarketUpdateScheduler.schedulePeriodic(this)
        MarketUpdateScheduler.refreshIfStale(this)
        enableEdgeToEdge()
        setContent {
            GoldSilverTrackerTheme {
                AppRoot()
            }
        }
    }
}
