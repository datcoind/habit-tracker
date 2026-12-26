package com.example.base.ui.fragments.habit.tutorial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.domain.habit.HabitTutorialRepository
import kotlinx.coroutines.launch

class HabitTutorialViewModel(private val repository: HabitTutorialRepository) : ViewModel() {
    val step = repository.step

    fun begin(after: () -> Unit) {
        viewModelScope.launch {
            repository.begin()
            after()
        }
    }

    fun next() {
        viewModelScope.launch { repository.advance() }
    }

    fun finish() {
        viewModelScope.launch { repository.finish() }
    }
}
