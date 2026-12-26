package com.example.base.ui.fragments.habit.editor

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitGoal
import com.example.base.domain.habit.HabitPeriod
import com.example.base.domain.habit.HabitTimeSource
import com.example.base.domain.habit.HabitType
import com.example.base.domain.habit.SystemHabitTimeSource
import com.example.base.ui.fragments.habit.catalog.HabitPreset
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class HabitEditorViewModel(
    private val savedState: SavedStateHandle,
    private val time: HabitTimeSource = SystemHabitTimeSource(),
) : ViewModel() {
    private val _draft = MutableStateFlow(savedState.get<Bundle>("habitDraft")?.let(::decode))
    val draft = _draft.asStateFlow()
    var dirty: Boolean
        get() = savedState["dirty"] ?: false
        private set(value) {
            savedState["dirty"] = value
        }

    fun start(habit: Habit) {
        set(habit)
        dirty = false
    }

    fun newHabit(
        type: HabitType,
        name: String = "",
        icon: Int = 39,
        goalType: HabitGoal = HabitGoal.OFF,
        goal: Int = 1,
    ) =
        start(
            Habit(
                UUID.randomUUID().toString(),
                name,
                created = time.now().date.toString(),
                type = type,
                icon = icon,
                goalType = goalType,
                goal = goal,
            )
        )

    internal fun fromPreset(preset: HabitPreset, name: String, color: Int) =
        start(
            Habit(
                UUID.randomUUID().toString(),
                name,
                created = time.now().date.toString(),
                type = preset.type,
                icon = preset.icon,
                color = color,
                dayPart = preset.dayPart,
                goalType = preset.goalType,
                goal = preset.goal,
                period = preset.period,
                frequency = preset.frequency,
                days = preset.days,
            )
        )

    fun update(change: (Habit) -> Habit) {
        val old = _draft.value ?: return
        val next = change(old)
        if (next != old) {
            set(next)
            dirty = true
        }
    }

    private fun set(h: Habit) {
        _draft.value = h
        savedState["habitDraft"] =
            Bundle().apply {
                putString("id", h.id)
                putString("name", h.name)
                putString(
                    "created",
                    h.created,
                )
                putString("type", h.type.name)
                putInt("icon", h.icon)
                putInt("color", h.color)
                putInt(
                    "days",
                    h.days,
                )
                putInt("dayPart", h.dayPart)
                putString("period", h.period.name)
                putInt(
                    "frequency",
                    h.frequency,
                )
                putString("goalType", h.goalType.name)
                putInt("goal", h.goal)
                putString(
                    "endDate",
                    h.endDate,
                )
                putString("encouragement", h.encouragement)
                putInt("reminder", h.reminder ?: -1)
            }
    }

    private fun decode(b: Bundle) =
        Habit(
            b.getString("id")!!,
            b.getString("name", ""),
            created = b.getString("created")!!,
            type = HabitType.valueOf(b.getString("type")!!),
            icon = b.getInt("icon"),
            color = b.getInt("color"),
            days = b.getInt("days"),
            dayPart = b.getInt("dayPart"),
            period = HabitPeriod.valueOf(b.getString("period")!!),
            frequency = b.getInt("frequency"),
            goalType = HabitGoal.valueOf(b.getString("goalType")!!),
            goal = b.getInt("goal"),
            endDate = b.getString("endDate"),
            encouragement = b.getString("encouragement", ""),
            reminder = b.getInt("reminder", -1).takeIf { it >= 0 },
        )
}
