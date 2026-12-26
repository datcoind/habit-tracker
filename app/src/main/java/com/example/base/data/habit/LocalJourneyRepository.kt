package com.example.base.data.habit

import android.content.Context
import com.example.base.domain.habit.Journey
import com.example.base.domain.habit.JourneyProgress
import com.example.base.domain.habit.JourneyRepository
import com.example.base.domain.habit.JourneyTask
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LocalJourneyRepository(
    private val context: Context,
    storageName: String = "habit_journeys_v1",
) : JourneyRepository {
    private val prefs = context.getSharedPreferences(storageName, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _progress = MutableStateFlow(read())
    override val progress = _progress.asStateFlow()
    private var cached: List<Journey>? = null
    private var cachedLanguage: String? = null

    override suspend fun catalog(): List<Journey> =
        withContext(Dispatchers.IO) {
            val language = java.util.Locale.getDefault().language
            if (cachedLanguage == language && cached != null) return@withContext cached!!
            val file = "reference_journeys_${language}.json"
            val introductions = runCatching {
                context.assets.open("reference_journey_introductions.json").bufferedReader().use {
                    JSONObject(it.readText())
                }
            }
                .getOrDefault(JSONObject())
            val input = runCatching {
                context.assets.open(file)
            }
                .getOrElse { context.assets.open("reference_journeys.json") }
            input
                .bufferedReader()
                .use { reader ->
                    val a = JSONArray(reader.readText())
                    List(a.length()) { i ->
                        val j = a.getJSONObject(i)
                        val tasks = j.getJSONArray("tasks")
                        val intro = introductions.optJSONObject(j.getInt("id").toString())
                        fun strings(key: String): List<String> {
                            val values = intro?.optJSONArray(key) ?: return emptyList()
                            return List(values.length()) { values.getString(it) }
                        }
                        Journey(
                            j.getInt("id"),
                            j.getString("title"),
                            j.getString("description"),
                            j.getString("image"),
                            List(tasks.length()) { k ->
                                val t = tasks.getJSONObject(k)
                                JourneyTask(
                                    t.getString("title"),
                                    t.getString("description"),
                                    t.getString("icon"),
                                )
                            },
                            keyResults = strings("keys"),
                            expectations = strings("expectations"),
                        )
                    }
                }
                .also {
                    cached = it
                    cachedLanguage = language
                }
        }

    private fun read(): List<JourneyProgress> = runCatching {
        val a = JSONArray(prefs.getString("progress", "[]"))
        List(a.length()) { i ->
            val p = a.getJSONObject(i)
            val d = p.getJSONArray("completed")
            JourneyProgress(
                p.getInt("id"),
                p.getString("started"),
                List(d.length()) { d.getString(it) }.toSet(),
            )
        }
    }
        .getOrDefault(emptyList())

    private fun save(list: List<JourneyProgress>) {
        val a = JSONArray()
        list.forEach { p ->
            a.put(
                JSONObject()
                    .put("id", p.journeyId)
                    .put("started", p.started)
                    .put("completed", JSONArray(p.completed.toList()))
            )
        }
        check(prefs.edit().putString("progress", a.toString()).commit())
        _progress.value = list
    }

    override suspend fun join(id: Int) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                require(catalog().any { it.id == id })
                if (_progress.value.none { it.journeyId == id })
                    save(_progress.value + JourneyProgress(id, LocalDate.now().toString()))
            }
        }

    override suspend fun restart(id: Int) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                require(catalog().any { it.id == id })
                save(
                    _progress.value.filterNot { it.journeyId == id } +
                        JourneyProgress(
                            id,
                            LocalDate.now().toString(),
                        )
                )
            }
        }

    override suspend fun quit(id: Int) =
        withContext(Dispatchers.IO) {
            mutex.withLock { save(_progress.value.filterNot { it.journeyId == id }) }
        }

    override suspend fun toggle(id: Int, day: Int, task: Int) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val journey = catalog().first { it.id == id }
                require(task in journey.tasks.indices)
                val p = _progress.value.first { it.journeyId == id }
                require(day in 1..p.currentDay(LocalDate.now()))
                val key = "$day:$task"
                save(
                    _progress.value.map {
                        if (it.journeyId != id) it
                        else
                            it.copy(
                                completed =
                                    if (key in it.completed) it.completed - key
                                    else it.completed + key
                            )
                    }
                )
            }
        }

    internal fun reload() {
        _progress.value = read()
    }
}
