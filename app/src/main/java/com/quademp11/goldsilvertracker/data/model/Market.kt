package com.quademp11.goldsilvertracker.data.model

/**
 * Price market the dashboard shows rates for. Only a label and currency are
 * defined. No rates are supplied yet.
 */
enum class Market(val currencyCode: String) {
    PAKISTAN_LOCAL("PKR"),
    INTERNATIONAL("USD")
}
