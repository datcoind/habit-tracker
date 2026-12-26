package com.example.base.data.habit

import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitGoal
import com.example.base.domain.habit.HabitNote
import com.example.base.domain.habit.HabitPeriod
import com.example.base.domain.habit.HabitScheduleVersion
import com.example.base.domain.habit.HabitType
import com.example.base.domain.habit.validated
import org.json.JSONArray
import org.json.JSONObject

/** Optional keys preserve compatibility with v1 installs and existing backup files. */
internal object HabitJson {
    private fun JSONObject.stringSet(key: String): Set<String> =
        optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
            ?: emptySet()

    fun read(h: JSONObject): Habit {
        val progress = h.optJSONObject("progress") ?: JSONObject()
        val notes = h.optJSONObject("notes") ?: JSONObject()
        val lastProgress = h.optJSONObject("lastProgress") ?: JSONObject()
        val versions = h.optJSONArray("scheduleHistory") ?: JSONArray()
        return Habit(
                h.getString("id"),
                h.getString("name"),
                h.getInt("minutes"),
                h.getString("created"),
                h.stringSet("dates"),
                h.optString("archivedAt").takeIf { it.isNotBlank() && it != "null" },
                type = HabitType.valueOf(h.optString("type", "REGULAR")),
                icon = h.optInt("icon", 73),
                color = h.optInt("color", 0),
                days = h.optInt("days", 127),
                period = HabitPeriod.valueOf(h.optString("period", "DAYS")),
                frequency = h.optInt("frequency", 1),
                dayPart = h.optInt("dayPart", 0),
                goalType = HabitGoal.valueOf(h.optString("goalType", "OFF")),
                goal = h.optInt("goal", 1),
                endDate = h.optString("endDate").takeIf { it.isNotBlank() && it != "null" },
                encouragement = h.optString("encouragement", ""),
                reminder =
                    if (h.has("reminder") && !h.isNull("reminder")) h.getInt("reminder") else null,
                progress = progress.keys().asSequence().associateWith { progress.getInt(it) },
                lastProgress =
                    lastProgress.keys().asSequence().associateWith { lastProgress.getInt(it) },
                skippedDates = h.stringSet("skipped"),
                scheduleHistory =
                    List(versions.length()) { i ->
                        val v = versions.getJSONObject(i)
                        HabitScheduleVersion(
                            v.getString("effective"),
                            HabitType.valueOf(v.getString("type")),
                            v.getInt("days"),
                            HabitPeriod.valueOf(v.getString("period")),
                            v.getInt("frequency"),
                            v.getInt("dayPart"),
                            HabitGoal.valueOf(v.getString("goalType")),
                            v.getInt("goal"),
                            v.optString("endDate").takeIf { it.isNotBlank() && it != "null" },
                        )
                    },
                notes =
                    notes.keys().asSequence().associateWith {
                        val n = notes.getJSONObject(it)
                        HabitNote(
                            n.optString("text", ""),
                            n.optInt("mood", -1),
                        )
                    },
            )
            .validated()
    }

    fun write(h: Habit): JSONObject =
        JSONObject()
            .put("id", h.id)
            .put("name", h.name)
            .put("minutes", h.minutes)
            .put("created", h.created)
            .put("archivedAt", h.archivedAt)
            .put("dates", JSONArray(h.completedDates.toList()))
            .put("type", h.type.name)
            .put("icon", h.icon)
            .put("color", h.color)
            .put("days", h.days)
            .put("period", h.period.name)
            .put("frequency", h.frequency)
            .put("dayPart", h.dayPart)
            .put("goalType", h.goalType.name)
            .put("goal", h.goal)
            .put("endDate", h.endDate)
            .put("encouragement", h.encouragement)
            .put("reminder", h.reminder)
            .put(
                "scheduleHistory",
                JSONArray().apply {
                    h.scheduleHistory.forEach { v ->
                        put(
                            JSONObject()
                                .put("effective", v.effective)
                                .put("type", v.type.name)
                                .put("days", v.days)
                                .put("period", v.period.name)
                                .put("frequency", v.frequency)
                                .put("dayPart", v.dayPart)
                                .put("goalType", v.goalType.name)
                                .put("goal", v.goal)
                                .put("endDate", v.endDate)
                        )
                    }
                },
            )
            .put("lastProgress", JSONObject(h.lastProgress))
            .put("progress", JSONObject(h.progress))
            .put("skipped", JSONArray(h.skippedDates.toList()))
            .put(
                "notes",
                JSONObject().apply {
                    h.notes.forEach { (date, n) ->
                        put(
                            date,
                            JSONObject().put("text", n.text).put("mood", n.mood),
                        )
                    }
                },
            )
}
