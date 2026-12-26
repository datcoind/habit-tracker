package com.example.base.ui.fragments.habit.journey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.domain.habit.HabitRepository
import com.example.base.domain.habit.Journey
import com.example.base.domain.habit.JourneyRepository
import com.example.base.domain.habit.RecommendJourneysUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class JourneyViewModel(
    private val repository: JourneyRepository,
    private val habitRepository: HabitRepository,
    private val recommend: RecommendJourneysUseCase,
) : ViewModel() {
    private val _catalog = MutableStateFlow<List<Journey>>(emptyList())
    val catalog = _catalog.asStateFlow()
    val progress = repository.progress
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    init {
        retry()
    }

    fun retry() = perform { _catalog.value = repository.catalog() }

    fun recommended() = recommend(_catalog.value, habitRepository.profile.value.target)

    fun join(id: Int) = perform { repository.join(id) }

    fun restart(id: Int) = perform { repository.restart(id) }

    fun quit(id: Int) = perform { repository.quit(id) }

    fun toggle(id: Int, day: Int, task: Int) = perform { repository.toggle(id, day, task) }

    fun clearError() {
        _error.value = false
    }

    private fun perform(block: suspend () -> Unit) {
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
