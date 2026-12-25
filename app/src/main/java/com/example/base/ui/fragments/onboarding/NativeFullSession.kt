package com.example.base.ui.fragments.onboarding

/** One visible native page can complete only once, when SDK failure and Continue callbacks race. */
internal class NativeFullSession {
    private var finished = false

    fun finish(): Boolean {
        if (finished) return false
        finished = true
        return true
    }
}
