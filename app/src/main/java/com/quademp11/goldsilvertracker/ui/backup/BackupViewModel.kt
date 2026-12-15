package com.quademp11.goldsilvertracker.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.backup.BackupData
import com.quademp11.goldsilvertracker.backup.BackupManager
import com.quademp11.goldsilvertracker.backup.RestoreMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackupUiState(
    val lastBackup: Long? = null,
    val status: String = "",
    val preview: BackupData? = null,
    val pendingRestoreJson: String? = null
)

class BackupViewModel(private val manager: BackupManager) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun exportJson(): String {
        val data = manager.createBackup()
        _state.value = _state.value.copy(lastBackup = data.createdAtEpochMillis, status = "Backup created")
        return manager.toJson(data)
    }

    fun onFileSelected(json: String) {
        val data = manager.fromJson(json)
        val errors = manager.validate(data)
        if (errors.isNotEmpty()) {
            _state.value = _state.value.copy(status = errors.joinToString("; "), preview = null, pendingRestoreJson = null)
            return
        }
        _state.value = _state.value.copy(preview = data, pendingRestoreJson = json, status = "Backup validated")
    }

    fun restore(mode: RestoreMode) {
        val json = _state.value.pendingRestoreJson ?: return
        val data = manager.fromJson(json) ?: return
        viewModelScope.launch {
            val result = manager.restore(data, mode)
            _state.value = _state.value.copy(
                status = if (result.isSuccess) "Restore complete" else "Restore failed: ${result.exceptionOrNull()?.message}",
                preview = null,
                pendingRestoreJson = null
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { BackupViewModel(BackupManager(container)) }
        }
    }
}