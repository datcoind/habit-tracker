package com.example.base.ui.navigation

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.base.ui.activities.MainActivity
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

/** A whole pop/fallback batch is one transition, including navigation confirmed in a dialog. */
fun Fragment.habitNavigation(action: (NavController) -> Unit) {
    if (!isAdded || view == null) return
    val nav = findNavController()
    val origin = nav.currentBackStackEntry
    val owner = viewLifecycleOwner
    owner.lifecycleScope.launch {
        // Let a confirmation dialog/popup dismiss before handing the host to the ad SDK.
        yield()
        owner.lifecycle.withResumed {
            if (nav.currentBackStackEntry !== origin || parentFragmentManager.isStateSaved)
                return@withResumed
            val host = activity as? MainActivity
            if (host == null) action(nav)
            else
                host.navigateHabitWithAd(nav) {
                    if (nav.currentBackStackEntry === origin && !parentFragmentManager.isStateSaved)
                        action(nav)
                }
        }
    }
}

fun Fragment.habitNavigate(
    @IdRes destination: Int,
    args: Bundle? = null,
    options: NavOptions? = null,
) {
    if (!isAdded || view == null) return
    if (findNavController().currentDestination?.id == destination && args == null) return
    habitNavigation { it.navigate(destination, args, options) }
}

fun Fragment.habitBack() {
    if (!isAdded || view == null) return
    if (findNavController().previousBackStackEntry == null) {
        activity?.finish()
        return
    }
    habitNavigation { it.popBackStack() }
}

fun Fragment.habitBackTo(@IdRes destination: Int, inclusive: Boolean = false) {
    if (!isAdded || view == null) return
    if (findNavController().currentDestination?.id == destination && !inclusive) return
    habitNavigation { it.popBackStack(destination, inclusive) }
}
