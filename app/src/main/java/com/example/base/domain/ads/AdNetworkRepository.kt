package com.example.base.domain.ads

import kotlinx.coroutines.flow.StateFlow

data class AdNetworkSelection(val selected: String, val enabled: Boolean)
interface AdNetworkRepository {
    val selection: StateFlow<AdNetworkSelection>
    fun select(key: String): Boolean
    fun setEnabled(enabled: Boolean)
}
