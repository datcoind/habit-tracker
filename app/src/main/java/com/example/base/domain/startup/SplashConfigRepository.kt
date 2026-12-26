package com.example.base.domain.startup

data class SplashAdPolicy(val enabled: Boolean = false, val timeoutMillis: Long = 15_000)

interface SplashConfigRepository {
    /** Returns only after activated configuration or the usable offline fallback is ready. */
    suspend fun prepare(): SplashAdPolicy
}
