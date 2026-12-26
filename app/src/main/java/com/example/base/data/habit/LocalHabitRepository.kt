package com.example.base.data.habit

import android.content.Context
import com.example.base.domain.habit.DuplicateHabitException
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitNote
import com.example.base.domain.habit.HabitProfile
import com.example.base.domain.habit.HabitRepository
import com.example.base.domain.habit.HabitTimeSource
import com.example.base.domain.habit.SystemHabitTimeSource
import com.example.base.domain.habit.existingHabit
import com.example.base.domain.habit.forDate
import com.example.base.domain.habit.isScheduledOn
import com.example.base.domain.habit.preservingScheduleHistory
import com.example.base.domain.habit.restartedOn
import com.example.base.domain.habit.validated
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LocalHabitRepository(
    context: Context,
    storageName: String = "habit_local_v1",
    private val schedule: () -> Unit = {},
    private val time: HabitTimeSource = SystemHabitTimeSource(),
) : HabitRepository {
    private val prefs = context.getSharedPreferences(storageName, Context.MODE_PRIVATE)
    private val lock = Mutex()
    private val _profile = MutableStateFlow(readProfile())
    override val profile = _profile.asStateFlow()
    private val _habits = MutableStateFlow(readHabits())
    override val habits = _habits.asStateFlow()

    private fun readProfile(): HabitProfile = runCatching {
        val p = JSONObject(prefs.getString("profile", "{}")!!)
        HabitProfile(
            p.optInt("wake", 420),
            p.optInt("sleep", 1380),
            p.optInt("target", 0),
            p.optString("firstHabit", ""),
            p.optInt("goal", 10),
            p.optBoolean("finished", false),
            p.optJSONArray("targets")?.let { a -> List(a.length()) { a.optInt(it, -1) } }
                ?: listOf(p.optInt("target", 0)),
            p.optInt("firstHabitPresetId", -1).takeIf { it > 0 },
        )
    }
        .getOrDefault(HabitProfile())

    private fun readHabits(): List<Habit> = runCatching {
        val a = JSONArray(prefs.getString("habits", "[]"))
        List(a.length()) { i -> HabitJson.read(a.getJSONObject(i)) }
    }
        .getOrDefault(emptyList())

    private fun profileJson(p: HabitProfile) =
        JSONObject()
            .put("wake", p.wake)
            .put("sleep", p.sleep)
            .put("target", p.selectedTargets.first())
            .put("targets", JSONArray(p.selectedTargets))
            .put("firstHabit", p.firstHabit)
            .put("firstHabitPresetId", p.firstHabitPresetId ?: JSONObject.NULL)
            .put("goal", p.goal)
            .put("finished", p.finished)
            .toString()

    private fun habitsJson(habits: List<Habit>) =
        JSONArray().apply { habits.forEach { put(HabitJson.write(it)) } }.toString()

    private fun persist(list: List<Habit>) {
        check(prefs.edit().putString("habits", habitsJson(list)).commit())
        _habits.value = list
        schedule()
    }

    override suspend fun saveHabit(habit: Habit) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                val saved =
                    habit
                        .preservingScheduleHistory(
                            _habits.value.find { it.id == habit.id },
                            time.now().date,
                        )
                        .validated()
                if (saved.archivedAt == null) ensureUnique(saved)
                persist(
                    if (_habits.value.any { it.id == saved.id })
                        _habits.value.map { if (it.id == saved.id) saved else it }
                    else _habits.value + saved
                )
            }
        }

    private fun ensureUnique(habit: Habit) {
        _habits.value.existingHabit(habit.name, habit.id)?.let {
            throw DuplicateHabitException(it.id)
        }
    }

    private suspend fun changeRecord(id: String, date: String, change: (Habit) -> Habit) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                val day = LocalDate.parse(date)
                require(!day.isAfter(time.now().date))
                persist(
                    _habits.value.map {
                        if (it.id == id && it.isScheduledOn(day)) change(it) else it
                    }
                )
            }
        }

    override suspend fun recordProgress(id: String, date: String, value: Int) =
        changeRecord(id, date) { h ->
            require(value in 0..1440)
            h.copy(
                lastProgress =
                    if (value > (h.progress[date] ?: 0))
                        h.lastProgress + (date to (value - (h.progress[date] ?: 0)))
                    else h.lastProgress - date,
                progress = h.progress + (date to value),
                skippedDates = h.skippedDates - date,
                completedDates =
                    if (value >= h.forDate(LocalDate.parse(date)).goal) h.completedDates + date
                    else h.completedDates - date,
            )
        }

    override suspend fun skip(id: String, date: String) =
        changeRecord(id, date) { h ->
            h.copy(
                skippedDates =
                    if (date in h.skippedDates) h.skippedDates - date else h.skippedDates + date,
                completedDates = h.completedDates - date,
                progress = h.progress - date,
                lastProgress = h.lastProgress - date,
            )
        }

    override suspend fun saveNote(id: String, date: String, note: HabitNote) =
        changeRecord(id, date) { h ->
            require(note.text.length <= 4000 && note.mood in -1..4)
            h.copy(
                notes =
                    if (note.text.isBlank() && note.mood < 0) h.notes - date
                    else h.notes + (date to note)
            )
        }

    override suspend fun updateProfile(profile: HabitProfile) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                check(prefs.edit().putString("profile", profileJson(profile)).commit())
                _profile.value = profile
            }
        }

    override suspend fun finishSetup(name: String, minutes: Int) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                if (_profile.value.finished) return@withLock
                val list =
                    if (name.isBlank() || _habits.value.existingHabit(name) != null) _habits.value
                    else
                        _habits.value +
                            newHabit(
                                name,
                                minutes,
                            )
                val p = _profile.value.copy(finished = true)
                check(
                    prefs
                        .edit()
                        .putString("habits", habitsJson(list))
                        .putString("profile", profileJson(p))
                        .commit()
                )
                _habits.value = list
                _profile.value = p
            }
        }

    private fun newHabit(name: String, minutes: Int) =
        Habit(
            UUID.randomUUID().toString(),
            name.trim().take(80),
            minutes.coerceIn(0, 240),
            time.now().date.toString(),
        )

    override suspend fun addHabit(name: String, minutes: Int) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                require(name.isNotBlank())
                val habit = newHabit(name, minutes)
                ensureUnique(habit)
                val list = _habits.value + habit
                persist(list)
            }
        }

    override suspend fun resetHabit(id: String) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                val today = time.now().date
                persist(_habits.value.map { if (it.id == id) it.restartedOn(today) else it })
            }
        }

    override suspend fun deleteHabit(id: String) =
        withContext(Dispatchers.IO) {
            lock.withLock { persist(_habits.value.filterNot { it.id == id }) }
        }

    override suspend fun setArchived(id: String, archived: Boolean) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                if (!archived) _habits.value.find { it.id == id }?.let(::ensureUnique)
                val list =
                    _habits.value.map {
                        if (it.id != id) it
                        else
                            it.copy(archivedAt = if (archived) time.now().date.toString() else null)
                    }
                persist(list)
            }
        }

    override suspend fun toggle(id: String, date: String) =
        changeRecord(id, date) { h ->
            val done = date in h.completedDates
            h.copy(
                completedDates = if (done) h.completedDates - date else h.completedDates + date,
                skippedDates = h.skippedDates - date,
                progress =
                    if (done) h.progress - date
                    else h.progress + (date to h.forDate(LocalDate.parse(date)).goal),
            )
        }

    internal fun reload() {
        _profile.value = readProfile()
        _habits.value = readHabits()
    }
}
