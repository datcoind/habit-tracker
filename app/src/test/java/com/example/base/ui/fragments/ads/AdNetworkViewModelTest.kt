package com.example.base.ui.fragments.ads

import com.example.base.domain.ads.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test

class AdNetworkViewModelTest {
    private class Repository : AdNetworkRepository {
        override val selection = MutableStateFlow(AdNetworkSelection("nextgen", false))
        var busy = false

        override fun select(key: String): Boolean {
            if (busy) return false
            selection.value = selection.value.copy(selected = key)
            return true
        }

        override fun setEnabled(enabled: Boolean) {
            selection.value = selection.value.copy(enabled = enabled)
        }
    }

    @Test
    fun selectionAndEligibilityComeFromRepository() {
        val repository = Repository()
        val model = AdNetworkViewModel(repository)
        assertTrue(model.select("unity"))
        assertEquals("unity", model.selection.value.selected)
        model.setEnabled(true)
        assertTrue(model.selection.value.enabled)
    }

    @Test
    fun busyProviderKeepsSavedNetwork() {
        val repository = Repository()
        val model = AdNetworkViewModel(repository)
        repository.busy = true
        assertFalse(model.select("applovin"))
        assertEquals("nextgen", model.selection.value.selected)
    }
}
