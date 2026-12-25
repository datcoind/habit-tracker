package com.example.base.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class HabitFragmentNamesTest {
    @Test fun legacyNamesResolveToExistingFragmentClasses() {
        HabitFragmentNames.legacyNames.forEach { (old, current) ->
            assertEquals(current, HabitFragmentNames.resolve(old))
            Class.forName(current, false, javaClass.classLoader)
        }
    }

    @Test fun currentAndUnrelatedNamesStayUnchanged() {
        HabitFragmentNames.legacyNames.values.forEach {
            assertEquals(it, HabitFragmentNames.resolve(it))
        }
        assertEquals("unrelated.Fragment", HabitFragmentNames.resolve("unrelated.Fragment"))
    }
}
