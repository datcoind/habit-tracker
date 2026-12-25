package com.example.base.data.habit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.example.base.domain.habit.HabitMoment
import com.example.base.domain.habit.HabitTimeSource
import com.example.base.domain.habit.SystemHabitTimeSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy

/** Active only while a screen collects it. Recollection emits a fresh date after backgrounding. */
class AndroidHabitTimeSource(context: Context) : HabitTimeSource {
    private val appContext = context.applicationContext
    private val system = SystemHabitTimeSource()
    override fun now() = system.now()
    override val changes: Flow<HabitMoment> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(now())
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        trySend(now())
        awaitClose { appContext.unregisterReceiver(receiver) }
    }.distinctUntilChangedBy { it.date to it.zone }
}
