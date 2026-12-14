package com.quademp11.goldsilvertracker.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.WeightUnit

@Entity(
    tableName = "purchases",
    indices = [Index("purchaseDateEpochDay")]
)
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val metal: String,
    val quantity: Double,
    val unit: String,
    val quantityGrams: Double,
    val purity: String?,
    val customPurityPercent: Double?,
    val purityFactor: Double,
    val fineGrams: Double,
    val rate: Double,
    val rateUnit: String,
    val currency: String,
    val totalCost: Double,
    val purchaseDateEpochDay: Long,
    val fees: Double,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

fun PurchaseEntity.toDomain(): Purchase = Purchase(
    id = id,
    metal = MetalType.valueOf(metal),
    quantity = quantity,
    unit = WeightUnit.valueOf(unit),
    quantityGrams = quantityGrams,
    purity = purity?.let { GoldPurity.valueOf(it) },
    customPurityPercent = customPurityPercent,
    purityFactor = purityFactor,
    fineGrams = fineGrams,
    rate = rate,
    rateUnit = WeightUnit.valueOf(rateUnit),
    currency = Currency.valueOf(currency),
    totalCost = totalCost,
    purchaseDateEpochDay = purchaseDateEpochDay,
    fees = fees,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Purchase.toEntity(): PurchaseEntity = PurchaseEntity(
    id = id,
    metal = metal.name,
    quantity = quantity,
    unit = unit.name,
    quantityGrams = quantityGrams,
    purity = purity?.name,
    customPurityPercent = customPurityPercent,
    purityFactor = purityFactor,
    fineGrams = fineGrams,
    rate = rate,
    rateUnit = rateUnit.name,
    currency = currency.name,
    totalCost = totalCost,
    purchaseDateEpochDay = purchaseDateEpochDay,
    fees = fees,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)
