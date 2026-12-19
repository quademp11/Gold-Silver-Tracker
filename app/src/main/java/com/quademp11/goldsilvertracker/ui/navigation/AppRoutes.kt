package com.quademp11.goldsilvertracker.ui.navigation

/** Routes that are not part of the bottom bar. */
object AppRoutes {
    const val PURCHASE_ID_ARG = "purchaseId"
    const val PURCHASE_NEW = "purchase/new"
    const val PURCHASE_PATTERN = "purchase/{purchaseId}"
    const val PURCHASE_EDIT_PATTERN = "purchase/{purchaseId}/edit"

    const val SALE_ID_ARG = "saleId"
    const val SALE_NEW = "sale/new"
    const val SALE_PATTERN = "sale/{saleId}"

    fun purchase(id: Long): String = "purchase/$id"

    fun purchaseEdit(id: Long): String = "purchase/$id/edit"

    fun sale(id: Long): String = "sale/$id"
}
