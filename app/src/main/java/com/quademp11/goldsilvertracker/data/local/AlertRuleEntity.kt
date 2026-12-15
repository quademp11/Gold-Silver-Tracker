package com.quademp11.goldsilvertracker.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "alert_rules",
    indices = [Index("enabled"), Index("type")]
)
data class AlertRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val metal: String? = null,
    val market: String? = null,
    val currency: String = "PKR",
    val unit: String = "TOLA",
    val targetPrice: Double? = null,
    val percentThreshold: Double? = null,
    val windowMinutes: Int? = null,
    val cooldownMinutes: Int = 60,
    val enabled: Boolean = true,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)

@Entity(
    tableName = "alert_history",
    indices = [Index("ruleId"), Index("triggeredAt")]
)
data class AlertHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val triggeredAt: Long,
    val metal: String? = null,
    val market: String? = null,
    val price: Double? = null,
    val changePercent: Double? = null,
    val message: String = ""
)