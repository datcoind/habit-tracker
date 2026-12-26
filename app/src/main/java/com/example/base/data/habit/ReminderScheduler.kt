package com.example.base.data.habit

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.base.R
import com.example.base.domain.habit.ReminderPreference
import com.example.base.domain.habit.isRequiredOn
import com.example.base.ui.activities.MainActivity
import java.time.ZonedDateTime

object ReminderScheduler {
    fun readPreferences(context: Context): List<ReminderPreference> {
        val p = context.getSharedPreferences("habit_settings_v1", 0)
        val defaults =
            listOf(
                1350,
                500,
                860,
                1160,
            )
        return defaults.mapIndexed { i, time ->
            ReminderPreference(
                p.getBoolean(
                    "reminder_${i}_enabled",
                    false,
                ),
                p.getInt("reminder_${i}_time", time),
                p.getInt("reminder_${i}_days", 127),
            )
        }
    }

    fun reschedule(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val prefs = context.getSharedPreferences("habit_reminder_ids", 0)
        val habits = readHabits(context).filter { it.archivedAt == null && it.reminder != null }
        val ids = habits.map { it.id }.toSet()
        (prefs.getStringSet("ids", emptySet()).orEmpty() + ids).forEach { id ->
            alarm.cancel(habitPending(context, id))
        }
        habits.forEach { h ->
            val now = ZonedDateTime.now()
            val minute = h.reminder!!
            var next = now.withHour(minute / 60).withMinute(minute % 60).withSecond(0).withNano(0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            alarm.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                next.toInstant().toEpochMilli(),
                AlarmManager.INTERVAL_DAY,
                habitPending(context, h.id),
            )
        }
        prefs.edit().putStringSet("ids", ids).apply()

        readPreferences(context).forEachIndexed { i, p ->
            val intent = Intent(context, HabitReminderReceiver::class.java).putExtra("reminder", i)
            val pending =
                PendingIntent.getBroadcast(
                    context,
                    8100 + i,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            alarm.cancel(pending)
            if (p.enabled) {
                val now = ZonedDateTime.now()
                var next =
                    now.withHour(p.minute / 60).withMinute(p.minute % 60).withSecond(0).withNano(0)
                if (!next.isAfter(now)) next = next.plusDays(1)
                alarm.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    next.toInstant().toEpochMilli(),
                    AlarmManager.INTERVAL_DAY,
                    pending,
                )
            }
        }
    }

    private fun habitPending(context: Context, id: String) =
        PendingIntent.getBroadcast(
            context,
            8200,
            Intent(
                    context,
                    HabitReminderReceiver::class.java,
                )
                .setData(android.net.Uri.parse("habit-reminder://record/$id"))
                .putExtra("habitId", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    internal fun readHabits(context: Context) = runCatching {
        val a =
            org.json.JSONArray(
                context.getSharedPreferences("habit_local_v1", 0).getString("habits", "[]")
            )
        (0 until a.length()).map { HabitJson.read(a.getJSONObject(it)) }
    }
        .getOrDefault(emptyList())
}

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (
            intent.action in
                setOf(
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                )
        ) {
            ReminderScheduler.reschedule(context)
            return
        }
        val habitId = intent.getStringExtra("habitId")
        val habit = habitId?.let { id ->
            ReminderScheduler.readHabits(context).firstOrNull { it.id == id }
        }
        val index = intent.getIntExtra("reminder", -1)
        if (habitId != null) {
            val today = java.time.LocalDate.now()
            if (
                habit == null ||
                    habit.reminder == null ||
                    habit.archivedAt != null ||
                    !habit.isRequiredOn(
                        today,
                        context.getSharedPreferences("habit_settings_v1", 0).getInt("firstDay", 7),
                    ) ||
                    today.toString() in habit.completedDates ||
                    today.toString() in habit.skippedDates
            )
                return
        } else {
            val p = ReminderScheduler.readPreferences(context).getOrNull(index) ?: return
            if (
                !p.enabled ||
                    p.days and (1 shl (java.time.LocalDate.now().dayOfWeek.value - 1)) == 0
            )
                return
        }
        if (
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
        )
            return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26)
            manager.createNotificationChannel(
                NotificationChannel(
                    "habit_reminders",
                    "Habit reminders",
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            )
        val open =
            PendingIntent.getActivity(
                context,
                index,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat.Builder(context, "habit_reminders")
                .setSmallIcon(R.drawable.ic_notification_small)
                .setContentTitle(context.getString(R.string.habit_today))
                .setContentText(habit?.name ?: context.getString(R.string.habit_welcome))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(context)
            .notify(habitId?.hashCode() ?: (8100 + index), notification)
    }
}
