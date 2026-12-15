package com.quademp11.goldsilvertracker.ui.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.local.AlertHistoryEntity
import com.quademp11.goldsilvertracker.data.local.AlertRuleEntity
import com.quademp11.goldsilvertracker.data.repository.AlertRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlertsUiState(
    val rules: List<AlertRuleEntity> = emptyList(),
    val history: List<AlertHistoryEntity> = emptyList()
)

class AlertsViewModel(private val repository: AlertRepository) : ViewModel() {
    val uiState: StateFlow<AlertsUiState> = kotlinx.coroutines.flow.combine(
        repository.observeRules(),
        repository.observeHistory()
    ) { rules, history -> AlertsUiState(rules = rules, history = history) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AlertsUiState())

    fun toggle(rule: AlertRuleEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.update(rule.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { AlertsViewModel(container.alertRepository) }
        }
    }
}