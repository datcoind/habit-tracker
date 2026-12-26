package com.example.base.data.premium

import android.content.Context
import com.example.base.domain.premium.PremiumRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LocalPremiumRepository(context: Context, storageName: String = "premium_simulation_v1") : PremiumRepository {
    private val preferences = context.getSharedPreferences(storageName, Context.MODE_PRIVATE)
    private val value = MutableStateFlow(preferences.getBoolean("active", false))
    override val active = value.asStateFlow()
    private val mutex = Mutex()

    override suspend fun purchaseSimulated() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!value.value) {
                check(preferences.edit().putBoolean("active", true).commit())
                value.value = true
            }
        }
    }
}
