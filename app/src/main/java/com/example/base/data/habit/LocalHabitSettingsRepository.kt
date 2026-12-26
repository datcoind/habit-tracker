package com.example.base.data.habit

import android.content.Context
import com.example.base.domain.habit.HabitSettings
import com.example.base.domain.habit.HabitSettingsRepository
import com.example.base.domain.habit.ReminderPreference
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class LocalHabitSettingsRepository(
    private val context: Context,
    private val habits: LocalHabitRepository,
    private val journeys: LocalJourneyRepository,
    private val schedule: (Context) -> Unit = ReminderScheduler::reschedule,
    private val applyLanguage: (String) -> Unit = {},
) : HabitSettingsRepository {
    private val prefs = context.getSharedPreferences("habit_settings_v1", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    override val settings = _settings.asStateFlow()

    private fun read() =
        HabitSettings(
            prefs.getInt("firstDay", 7),
            prefs.getInt("afternoon", 720),
            prefs.getInt("evening", 1080),
            prefs.getString("language", "en") ?: "en",
            ReminderScheduler.readPreferences(context),
        )

    override suspend fun save(settings: HabitSettings) =
        withContext(Dispatchers.IO) {
            require(
                settings.firstDay in 1..7 &&
                    settings.afternoon in 0..1439 &&
                    settings.evening in 0..1439
            )
            val edit = prefs.edit()
            settings.reminders.forEachIndexed { i, v ->
                require(v.minute in 0..1439 && v.days in 1..127)
                edit
                    .putBoolean(
                        "reminder_${i}_enabled",
                        v.enabled,
                    )
                    .putInt("reminder_${i}_time", v.minute)
                    .putInt("reminder_${i}_days", v.days)
            }
            check(
                edit
                    .putInt("firstDay", settings.firstDay)
                    .putInt("afternoon", settings.afternoon)
                    .putInt("evening", settings.evening)
                    .putString("language", settings.language)
                    .commit()
            )
            if (settings.language != _settings.value.language) {
                applyLanguage(settings.language)
            }
            _settings.value = settings
            schedule(context)
        }

    override suspend fun saveFeedback(text: String) =
        withContext(Dispatchers.IO) {
            check(prefs.edit().putString("feedback", text.take(4000)).commit())
        }

    override suspend fun exportBackup(): String =
        withContext(Dispatchers.IO) {
            val h = context.getSharedPreferences("habit_local_v1", 0)
            val j = context.getSharedPreferences("habit_journeys_v1", 0)
            JSONObject()
                .put("format", "habit-tracker-backup")
                .put("version", 1)
                .put("profile", JSONObject(h.getString("profile", "{}")!!))
                .put("habits", org.json.JSONArray(h.getString("habits", "[]")))
                .put("journeys", org.json.JSONArray(j.getString("progress", "[]")))
                .put(
                    "settings",
                    JSONObject()
                        .put("firstDay", _settings.value.firstDay)
                        .put("afternoon", _settings.value.afternoon)
                        .put("evening", _settings.value.evening)
                        .put("language", _settings.value.language)
                        .put(
                            "reminders",
                            org.json.JSONArray().apply {
                                _settings.value.reminders.forEach {
                                    put(
                                        JSONObject()
                                            .put(
                                                "enabled",
                                                it.enabled,
                                            )
                                            .put("minute", it.minute)
                                            .put("days", it.days)
                                    )
                                }
                            },
                        ),
                )
                .toString(2)
        }

    override suspend fun restoreBackup(json: String) =
        withContext(Dispatchers.IO) {
            require(json.length <= 1_048_576)
            val root = JSONObject(json)
            require(
                root.getString("format") == "habit-tracker-backup" && root.getInt("version") == 1
            )
            val profile = root.getJSONObject("profile")
            val list = root.getJSONArray("habits")
            val progress = root.getJSONArray("journeys")
            val settings = root.getJSONObject("settings")
            require(list.length() <= 10000 && progress.length() <= 12)
            val ids = mutableSetOf<String>()
            repeat(list.length()) {
                val h = list.getJSONObject(it)
                HabitJson.read(h)
                require(ids.add(h.getString("id")) && h.getString("id").isNotBlank())
                require(h.getString("name").isNotBlank() && h.getString("name").length <= 80)
                require(h.getInt("minutes") in 0..240)
                LocalDate.parse(h.getString("created"))
                val dates = h.getJSONArray("dates")
                repeat(dates.length()) { d ->
                    LocalDate.parse(dates.getString(d))
                }
                h.optString("archivedAt")
                    .takeIf { it.isNotEmpty() && it != "null" }
                    ?.let { LocalDate.parse(it) }
            }
            val catalog = journeys.catalog()
            val journeyIds = mutableSetOf<Int>()
            repeat(progress.length()) {
                val p = progress.getJSONObject(it)
                val id = p.getInt("id")
                require(journeyIds.add(id))
                val journey = catalog.first { it.id == id }
                LocalDate.parse(p.getString("started"))
                val a = p.getJSONArray("completed")
                repeat(a.length()) {
                    val tokens = a.getString(it).split(':')
                    require(
                        tokens.size == 2 &&
                            tokens[0].toInt() in 1..30 &&
                            tokens[1].toInt() in journey.tasks.indices
                    )
                }
            }
            require(
                profile.optInt("wake", 420) in 0..1439 &&
                    profile.optInt(
                        "sleep",
                        1380,
                    ) in 0..1439 &&
                    profile.optInt("goal", 10) in 0..240
            )
            val newSettings =
                HabitSettings(
                    settings.getInt("firstDay"),
                    settings.getInt("afternoon"),
                    settings.getInt("evening"),
                    settings.optString("language", "en"),
                    settings.optJSONArray("reminders")?.let { a ->
                        require(a.length() == 4)
                        List(4) { i ->
                            val v = a.getJSONObject(i)
                            ReminderPreference(
                                v.getBoolean("enabled"),
                                v.getInt("minute"),
                                v.getInt("days"),
                            )
                        }
                    } ?: HabitSettings().reminders,
                )
            require(
                newSettings.firstDay in 1..7 &&
                    newSettings.afternoon in 0..1439 &&
                    newSettings.evening in 0..1439 &&
                    newSettings.reminders.all { it.minute in 0..1439 && it.days in 1..127 }
            )
            val h = context.getSharedPreferences("habit_local_v1", 0)
            val j = context.getSharedPreferences("habit_journeys_v1", 0)
            val oldProfile = h.getString("profile", "{}")
            val oldHabits = h.getString("habits", "[]")
            val oldProgress = j.getString("progress", "[]")
            val oldSettings = _settings.value
            try {
                check(
                    h.edit()
                        .putString("profile", profile.toString())
                        .putString("habits", list.toString())
                        .commit()
                )
                check(j.edit().putString("progress", progress.toString()).commit())
                save(newSettings)
            } catch (e: Exception) {
                h.edit().putString("profile", oldProfile).putString("habits", oldHabits).commit()
                j.edit().putString("progress", oldProgress).commit()
                save(oldSettings)
                throw e
            }
            habits.reload()
            journeys.reload()
        }

    override suspend fun writeBackup(destination: String) =
        withContext(Dispatchers.IO) {
            val json = exportBackup()
            checkNotNull(
                    context.contentResolver.openOutputStream(
                        android.net.Uri.parse(destination),
                        "wt",
                    )
                )
                .bufferedWriter()
                .use { it.write(json) }
        }

    override suspend fun readBackup(source: String): String =
        withContext(Dispatchers.IO) {
            val text =
                checkNotNull(context.contentResolver.openInputStream(android.net.Uri.parse(source)))
                    .bufferedReader()
                    .use { it.readTextLimited() }
            require(text.length <= 1_048_576)
            text
        }

    private fun java.io.Reader.readTextLimited(): String {
        val result = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            result.append(
                buffer,
                0,
                count,
            )
            require(result.length <= 1_048_576)
        }
        return result.toString()
    }

    override suspend fun clearAll() =
        withContext(Dispatchers.IO) {
            check(context.getSharedPreferences("habit_local_v1", 0).edit().clear().commit())
            check(context.getSharedPreferences("habit_journeys_v1", 0).edit().clear().commit())
            check(prefs.edit().clear().commit())
            habits.reload()
            journeys.reload()
            _settings.value = read()
            schedule(context)
        }
}
