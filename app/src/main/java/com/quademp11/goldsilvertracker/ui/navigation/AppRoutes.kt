package com.quademp11.goldsilvertracker.ui.navigation

/** Routes that are not part of the bottom bar. */
object AppRoutes {
    const val PURCHASE_ID_ARG = "purchaseId"
    const val PURCHASE_NEW = "purchase/new"
    const val PURCHASE_PATTERN = "purchase/{purchaseId}"

    fun purchase(id: Long): String = "purchase/$id"
}
