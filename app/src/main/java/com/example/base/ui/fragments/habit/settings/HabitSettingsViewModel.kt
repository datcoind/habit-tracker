package com.example.base.ui.fragments.habit.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.domain.habit.HabitSettings
import com.example.base.domain.habit.HabitSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HabitSettingsViewModel(private val repository: HabitSettingsRepository) : ViewModel() {
    internal var pendingRestore: String? = null
    val settings = repository.settings
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    fun clearError() {
        _error.value = false
    }

    fun save(value: HabitSettings, after: () -> Unit = {}) = work {
        repository.save(value)
        after()
    }

    fun feedback(text: String, after: () -> Unit) = work {
        repository.saveFeedback(text)
        after()
    }

    fun saveBackup(destination: String, after: () -> Unit) = work {
        repository.writeBackup(destination)
        after()
    }

    fun readBackup(source: String, after: (String) -> Unit) = work {
        after(repository.readBackup(source))
    }

    suspend fun exportBackup() = repository.exportBackup()

    fun restoreBackup(json: String, after: () -> Unit) = work {
        repository.restoreBackup(json)
        after()
    }

    fun clearAll(after: () -> Unit) = work {
        repository.clearAll()
        after()
    }

    private fun work(block: suspend () -> Unit) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _error.value = true
            } finally {
                _busy.value = false
            }
        }
    }
}
