package com.quademp11.goldsilvertracker.data.model

/**
 * Weight units the app stores and converts. The constants are exact:
 * 1 tola = 11.6638038 g, 1 troy ounce = 31.1034768 g.
 */
enum class WeightUnit(val gramsPerUnit: Double) {
    GRAM(1.0),
    TOLA(11.6638038),
    TROY_OUNCE(31.1034768)
}
