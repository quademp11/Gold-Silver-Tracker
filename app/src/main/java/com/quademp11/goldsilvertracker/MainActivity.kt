package com.quademp11.goldsilvertracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.quademp11.goldsilvertracker.ui.home.HomeRoute
import com.quademp11.goldsilvertracker.ui.theme.GoldSilverTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoldSilverTrackerTheme {
                HomeRoute()
            }
        }
    }
}
