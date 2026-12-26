package com.example.base.domain.ads

/** One navigation intent owns the fullscreen handoff until its continuation is consumed. */
class NavigationAdGate {
    enum class Stage { IDLE, LOADING, OPENING, SHOWING, FINISHING }

    var stage = Stage.IDLE
        private set
    private var generation = 0L
    val busy get() = stage != Stage.IDLE

    fun begin(): Long? {
        if (busy) return null
        generation++
        stage = Stage.LOADING
        return generation
    }

    fun claimShow(ticket: Long): Boolean {
        if (ticket != generation || stage != Stage.LOADING) return false
        stage = Stage.OPENING
        return true
    }

    fun opened(ticket: Long) {
        if (ticket == generation && stage == Stage.OPENING) stage = Stage.SHOWING
    }

    fun finish(ticket: Long, timeout: Boolean = false): Boolean {
        if (ticket != generation || stage == Stage.IDLE || stage == Stage.FINISHING) return false
        if (timeout && stage != Stage.LOADING) return false
        stage = Stage.FINISHING
        return true
    }

    fun release(ticket: Long) {
        if (ticket == generation && stage == Stage.FINISHING) stage = Stage.IDLE
    }

    fun cancel() {
        generation++
        stage = Stage.IDLE
    }
}

/** One request for a first-open Intro session; reopening a finished profile never requests. */
class IntroNativeGate {
    var attempted = false
        private set

    fun begin(firstOpen: Boolean, eligible: Boolean): Boolean {
        if (!firstOpen || !eligible || attempted) return false
        attempted = true
        return true
    }
}
