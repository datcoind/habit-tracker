package com.example.base.ui.navigation

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.FragmentNavigator
import androidx.navigation.fragment.findNavController
import com.example.base.R
import kotlinx.coroutines.launch

/** Wait for ad dismissal/resume, and reject callbacks from an outgoing screen. */
private fun Fragment.withCurrentScreen(action: (NavController) -> Unit) {
    if (!isAdded || view == null) return
    val controller = findNavController()
    val destination = controller.currentDestination as? FragmentNavigator.Destination ?: return
    if (destination.className != javaClass.name) return
    val origin = controller.currentBackStackEntry
    val owner = viewLifecycleOwner
    owner.lifecycleScope.launch {
        owner.lifecycle.withResumed {
            if (controller.currentBackStackEntry === origin && !parentFragmentManager.isStateSaved) action(
                controller
            )
        }
    }
}

fun Fragment.navigateTo(
    @IdRes destination: Int,
    args: Bundle = Bundle(),
    replaceCurrent: Boolean = false,
    onNavigated: () -> Unit = {}
) {
    withCurrentScreen { controller ->
        val options = NavOptions.Builder().setLaunchSingleTop(true)
        if (replaceCurrent) controller.currentDestination?.id?.let { options.setPopUpTo(it, true) }
        controller.navigate(destination, args, options.build())
        onNavigated()
    }
}

fun Fragment.navigateHome(recreateHost: Boolean = false, onNavigated: () -> Unit = {}) {
    withCurrentScreen { controller ->
        controller.navigate(
            R.id.mainFragment, null, NavOptions.Builder()
                .setPopUpTo(R.id.navigation, false).setLaunchSingleTop(true).build()
        )
        com.example.base.ui.base.storage.AppPrefers.firstOpen = false
        onNavigated()
        if (recreateHost) requireActivity().recreate()
    }
}

fun Fragment.navigateBack() {
    if (activity is com.example.base.ui.activities.MainActivity &&
        findNavController().graph.id == R.id.habit_graph) {
        habitBack()
        return
    }
    withCurrentScreen { controller ->
        if (!controller.popBackStack()) requireActivity().finish()
    }
}

