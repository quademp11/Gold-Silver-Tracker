package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterTest {

    @Test
    fun `one tola is 11 point 6638038 grams`() {
        assertEquals(11.6638038, UnitConverter.toGrams(1.0, WeightUnit.TOLA), 0.0)
        assertEquals(11.6638038, UnitConverter.GRAMS_PER_TOLA, 0.0)
    }

    @Test
    fun `one troy ounce is 31 point 1034768 grams`() {
        assertEquals(31.1034768, UnitConverter.toGrams(1.0, WeightUnit.TROY_OUNCE), 0.0)
        assertEquals(31.1034768, UnitConverter.GRAMS_PER_TROY_OUNCE, 0.0)
    }

    @Test
    fun `grams stay unchanged`() {
        assertEquals(25.5, UnitConverter.toGrams(25.5, WeightUnit.GRAM), 0.0)
    }

    @Test
    fun `grams convert back to the same value`() {
        val grams = UnitConverter.toGrams(3.5, WeightUnit.TOLA)

        assertEquals(3.5, UnitConverter.fromGrams(grams, WeightUnit.TOLA), 0.0000001)
        assertEquals(
            3.5,
            UnitConverter.fromGrams(
                UnitConverter.toGrams(3.5, WeightUnit.TROY_OUNCE),
                WeightUnit.TROY_OUNCE
            ),
            0.0000001
        )
    }

    @Test
    fun `grams convert to tola and troy ounce`() {
        assertEquals(1.0, UnitConverter.tolaFromGrams(11.6638038), 0.0000001)
        assertEquals(1.0, UnitConverter.troyOunceFromGrams(31.1034768), 0.0000001)
    }

    @Test
    fun `round keeps the requested decimals`() {
        assertEquals(1.235, UnitConverter.round(1.23456, 3), 0.0)
        assertEquals(1.23, UnitConverter.round(1.23456, 2), 0.0)
    }
}
