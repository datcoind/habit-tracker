package com.example.base.firebase

import com.example.base.MyApplication
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent

object TrackEvent {
    private val firebaseAnalytics by lazy {
        FirebaseAnalytics.getInstance(MyApplication.instance)
    }
    private val sessionLoggedEvents = mutableSetOf<String>()
    private var currentSession2 = false

    object Event {
        const val SPLASH_VIEW = "splash_view"
        const val SPLASH_SS_VIEW = "splash_ss_view"
        const val INTER_SPLASH_VIEW = "inter_splash_view"
        const val LANGUAGE_1_VIEW = "language_1_view"
        const val LANGUAGE_1_SS_VIEW = "language_1_ss_view"
        const val LANGUAGE_1_CLICK_LANGUAGE = "language_1_click_language"
        const val LANGUAGE_2_VIEW = "language_2_view"
        const val LANGUAGE_2_SS_VIEW = "language_2_ss_view"
        const val LANGUAGE_2_CLICK_NEXT = "language_2_click_next"
        const val OB1_VIEW = "ob1_view"
        const val OB1_SS_VIEW = "ob1_ss_view"
        const val OB2_VIEW = "ob2_view"
        const val OB2_SS_VIEW = "ob2_ss_view"
        const val OB_FULLSCREEN_VIEW = "ob_fullscreen_view"
        const val OB_FULLSCREEN_SS_VIEW = "ob_fullscreen_ss_view"
        const val OB3_VIEW = "ob3_view"
        const val OB3_SS_VIEW = "ob3_ss_view"
        const val MAIN_VIEW = "main_view"
    }

    fun logScreenView(screenName: String) {
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            param(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            param(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
        }
    }

    fun logScreenTime(screenName: String, durationMs: Long) {
        firebaseAnalytics.logEvent("screen_time") {
            param(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            param(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
            param("duration_ms", durationMs.coerceAtLeast(0L))
        }
    }

    fun logEvent(eventName: String) {
        firebaseAnalytics.logEvent(eventName, null)
    }

    @Synchronized
    fun beginSession(isSession2: Boolean, resetEvents: Boolean) {
        currentSession2 = isSession2
        if (resetEvents) {
            sessionLoggedEvents.clear()
        }
    }

    @Synchronized
    fun isCurrentSession2(): Boolean {
        return currentSession2
    }

    @Synchronized
    fun logEventOncePerSession(eventName: String) {
        if (sessionLoggedEvents.add(eventName)) {
            logEvent(eventName)
        }
    }

    @Synchronized
    fun resetSessionEvents() {
        sessionLoggedEvents.clear()
    }

    fun logViewEventOncePerSession(
        eventName: String,
        session2EventName: String,
        isSession2: Boolean
    ) {
        if (isSession2) {
            logEventOncePerSession(session2EventName)
        } else {
            logEventOncePerSession(eventName)
        }
    }

    fun logViewEventOncePerSession(eventName: String, session2EventName: String) {
        logViewEventOncePerSession(eventName, session2EventName, isCurrentSession2())
    }
}
