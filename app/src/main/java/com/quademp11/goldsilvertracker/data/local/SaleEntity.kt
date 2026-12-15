package com.quademp11.goldsilvertracker.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit

/**
 * A sale row. [transactionId] is a stable, unique string id that never changes
 * when the row is edited. The auto generated [id] is the Room primary key.
 */
@Entity(
    tableName = "sales",
    indices = [
        Index(value = ["transactionId"], unique = true),
        Index("saleDateEpochDay")
    ]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: String,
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
    val grossAmount: Double,
    val fees: Double,
    val netAmount: Double,
    val saleDateEpochDay: Long,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

fun SaleEntity.toDomain(): Sale = Sale(
    id = id,
    transactionId = transactionId,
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
    grossAmount = grossAmount,
    fees = fees,
    netAmount = netAmount,
    saleDateEpochDay = saleDateEpochDay,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Sale.toEntity(): SaleEntity = SaleEntity(
    id = id,
    transactionId = transactionId,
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
    grossAmount = grossAmount,
    fees = fees,
    netAmount = netAmount,
    saleDateEpochDay = saleDateEpochDay,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)
