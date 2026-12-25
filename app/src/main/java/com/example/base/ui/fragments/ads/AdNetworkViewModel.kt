package com.example.base.ui.fragments.ads

import androidx.lifecycle.ViewModel
import com.example.base.domain.ads.AdNetworkRepository

class AdNetworkViewModel(private val repository: AdNetworkRepository) : ViewModel() {
    val selection = repository.selection
    fun select(key: String) = repository.select(key)
    fun setEnabled(enabled: Boolean) = repository.setEnabled(enabled)
}
