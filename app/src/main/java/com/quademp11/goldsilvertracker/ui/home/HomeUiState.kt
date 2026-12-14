package com.quademp11.goldsilvertracker.ui.home

import com.quademp11.goldsilvertracker.data.model.MetalPrice

data class HomeUiState(
    val isLoading: Boolean = false,
    val prices: List<MetalPrice> = emptyList()
) {
    val isEmpty: Boolean
        get() = !isLoading && prices.isEmpty()
}
