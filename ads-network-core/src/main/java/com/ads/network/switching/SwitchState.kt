package com.ads.network.switching

/** Main-thread state; separated from SDKs so switch/ownership rules can be unit tested. */
internal class SwitchState {
    var network: AdNetwork? = null
        private set
    var generation = 0L
        private set
    private var fullscreen: Any? = null
    val busy get() = fullscreen != null

    fun select(network: AdNetwork?): Boolean {
        if (busy) return false
        if (this.network != network) {
            this.network = network
            generation++
        }
        return true
    }

    fun invalidate() {
        generation++
    }

    fun accepts(generation: Long) = this.generation == generation
    fun reserve(owner: Any): Boolean {
        if (busy) return false
        fullscreen = owner
        return true
    }

    fun release(owner: Any) {
        if (fullscreen === owner) fullscreen = null
    }
}
