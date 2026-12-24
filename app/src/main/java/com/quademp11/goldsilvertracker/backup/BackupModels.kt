package com.quademp11.goldsilvertracker.backup

import com.quademp11.goldsilvertracker.data.local.AlertRuleEntity
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

data class OverlayBackup(
    val enabled: Boolean = false,
    val mode: String = "OFF",
    val x: Int = 100,
    val y: Int = 100,
    val alpha: Float = 0.9f,
    val size: Float = 1.0f,
    val showGold: Boolean = true,
    val showSilver: Boolean = true,
    val showPortfolio: Boolean = true,
    val showPl: Boolean = true,
    val defaultExpanded: Boolean = false,
    val market: String = "PAKISTAN_LOCAL",
    val displayCurrency: String = "PKR"
)

data class BackupData(
    val schemaVersion: Int = 1,
    val createdAtEpochMillis: Long = 0L,
    val purchases: List<Purchase> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val alertRules: List<AlertRuleEntity> = emptyList(),
    val overlay: OverlayBackup = OverlayBackup(),
    val purchaseCount: Int = 0,
    val saleCount: Int = 0,
    val alertCount: Int = 0
)