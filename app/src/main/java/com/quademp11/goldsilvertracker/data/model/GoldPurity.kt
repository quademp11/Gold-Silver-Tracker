package com.quademp11.goldsilvertracker.data.model

/**
 * Gold purity choices. Karat gold uses karat / 24 as its fine fraction.
 * A custom purity is entered as a percentage (for example 91.6).
 */
enum class GoldPurity(val karat: Int?) {
    K24(24),
    K22(22),
    K21(21),
    K18(18),
    CUSTOM(null);

    fun purityFactor(customPercent: Double?): Double {
        if (this == CUSTOM) {
            return ((customPercent ?: 0.0).coerceIn(0.0, 100.0)) / 100.0
        }
        return (karat ?: 24) / 24.0
    }
}
