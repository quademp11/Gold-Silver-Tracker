package com.quademp11.goldsilvertracker.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {

    @Test
    fun `empty state is true when not loading and no prices`() {
        val state = HomeUiState()

        assertTrue(state.isEmpty)
    }

    @Test
    fun `empty state is false while loading`() {
        val state = HomeUiState(isLoading = true)

        assertFalse(state.isEmpty)
    }
}
