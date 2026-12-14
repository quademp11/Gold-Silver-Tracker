package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.WeightUnit

/** Converts weights to and from grams. All stored quantities use grams. */
object UnitConverter {

    const val GRAMS_PER_TOLA = 11.6638038
    const val GRAMS_PER_TROY_OUNCE = 31.1034768

    fun toGrams(value: Double, unit: WeightUnit): Double = value * unit.gramsPerUnit

    fun fromGrams(grams: Double, unit: WeightUnit): Double = grams / unit.gramsPerUnit

    fun tolaFromGrams(grams: Double): Double = grams / GRAMS_PER_TOLA

    fun troyOunceFromGrams(grams: Double): Double = grams / GRAMS_PER_TROY_OUNCE

    fun round(value: Double, decimals: Int = 3): Double {
        var factor = 1.0
        repeat(decimals) { factor *= 10 }
        return kotlin.math.round(value * factor) / factor
    }
}
