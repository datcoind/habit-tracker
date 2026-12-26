package com.example.base.ui.fragments.habit.shared.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.domain.habit.HabitProfile
import com.example.base.domain.habit.HabitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HabitEffect {
    data class DayCompleted(val streak: Int) : HabitEffect
}

class HabitViewModel(
    private val repository: HabitRepository,
    private val calculateHistory: com.example.base.domain.habit.CalculateHistoryUseCase,
    private val time: com.example.base.domain.habit.HabitTimeSource =
        com.example.base.domain.habit.SystemHabitTimeSource(),
    private val buildFirstHabit: com.example.base.domain.habit.BuildFirstHabitUseCase =
        com.example.base.domain.habit.BuildFirstHabitUseCase(),
    private val firstWeekday: () -> Int = { 1 },
) : ViewModel() {
    private val _effects = MutableSharedFlow<HabitEffect>()
    val effects = _effects.asSharedFlow()
    val timeChanges
        get() = time.changes

    fun now() = time.now()

    val profile = repository.profile
    val habits = repository.habits
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _failed = MutableStateFlow(false)
    val failed = _failed.asStateFlow()

    fun history(firstDay: Int = firstWeekday()) =
        calculateHistory(habits.value, time.now().date, firstDay)

    fun clearError() {
        _failed.value = false
    }

    fun saveProfile(p: HabitProfile, after: () -> Unit) = work {
        repository.updateProfile(p)
        after()
    }

    fun finish(name: String, minutes: Int, after: () -> Unit) = work {
        repository.finishSetup(name, minutes)
        after()
    }

    fun finishGuide(template: com.example.base.domain.habit.Habit?, after: () -> Unit) = work {
        val habit =
            buildFirstHabit(
                profile.value,
                template,
                java.util.UUID.randomUUID().toString(),
                now().date,
            )
        persistGuide(habit)
        after()
    }

    fun completeGuide(habit: com.example.base.domain.habit.Habit?, after: () -> Unit) = work {
        persistGuide(habit)
        after()
    }

    private suspend fun persistGuide(habit: com.example.base.domain.habit.Habit?) {
        if (
            habit != null &&
                repository.habits.value.none {
                    it.archivedAt == null &&
                        it.name.equals(
                            habit.name,
                            true,
                        )
                }
        )
            repository.saveHabit(habit)
        repository.finishSetup("", 0)
    }

    fun add(name: String) = work { repository.addHabit(name, 0) }

    fun reset(id: String, after: () -> Unit = {}) = work {
        repository.resetHabit(id)
        after()
    }

    fun delete(id: String, after: () -> Unit) = work {
        repository.deleteHabit(id)
        after()
    }

    fun archive(id: String, archived: Boolean, after: () -> Unit = {}) = work {
        repository.setArchived(id, archived)
        after()
    }

    fun toggle(id: String, date: String) = record(date) { repository.toggle(id, date) }

    fun saveHabit(
        habit: com.example.base.domain.habit.Habit,
        onDuplicate: (String) -> Unit = {},
        after: () -> Unit,
    ) = work {
        try {
            repository.saveHabit(habit)
            after()
        } catch (e: com.example.base.domain.habit.DuplicateHabitException) {
            onDuplicate(e.existingId)
        }
    }

    fun progress(id: String, date: String, value: Int, after: () -> Unit = {}) =
        record(date) {
            repository.recordProgress(id, date, value)
            after()
        }

    fun skip(id: String, date: String) = record(date) { repository.skip(id, date) }

    fun note(
        id: String,
        date: String,
        note: com.example.base.domain.habit.HabitNote,
        after: () -> Unit = {},
    ) = work {
        repository.saveNote(id, date, note)
        after()
    }

    private fun record(date: String, action: suspend () -> Unit) = work {
        val today = time.now().date
        val firstDay = firstWeekday()
        val before = calculateHistory(habits.value, today, firstDay).perfectDays
        action()
        val after = calculateHistory(habits.value, today, firstDay)
        if (time.now().date == today && date == today.toString() && after.perfectDays > before)
            _effects.emit(HabitEffect.DayCompleted(after.currentStreak))
    }

    private fun work(action: suspend () -> Unit) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _failed.value = true
            } finally {
                _busy.value = false
            }
        }
    }
}
