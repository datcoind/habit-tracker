package com.example.base.ui.fragments.habit.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.domain.premium.PremiumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PremiumViewModel(private val repository: PremiumRepository) : ViewModel() {
    val active = repository.active
    private val buying = MutableStateFlow(false)
    val busy = buying.asStateFlow()
    private val failure = MutableStateFlow(false)
    val failed = failure.asStateFlow()

    fun buy() {
        if (buying.value || active.value) return
        buying.value = true
        failure.value = false
        viewModelScope.launch {
            try {
                repository.purchaseSimulated()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failure.value = true
            } finally {
                buying.value = false
            }
        }
    }
}
