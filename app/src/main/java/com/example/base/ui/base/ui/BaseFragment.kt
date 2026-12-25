package com.example.base.ui.base.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.core.graphics.Insets
import androidx.fragment.app.Fragment
import androidx.viewbinding.ViewBinding
import com.example.base.firebase.TrackEvent
import com.example.base.ui.base.extension.observeSystemWindowInsets
import com.example.base.ui.navigation.navigateBack
import java.util.Locale

abstract class BaseFragment<T : ViewBinding> : Fragment() {
    private var _binding: T? = null
    protected val binding: T
        get() = checkNotNull(_binding) { "Binding is only available during the view lifecycle" }

    private lateinit var callback: OnBackPressedCallback

    var enableBackPressed: Boolean = false
        set(value) {
            if (::callback.isInitialized) callback.isEnabled = value
            field = value
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        _binding = getViewBinding()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        callback = requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            enabled = enableBackPressed
        ) { onBackPressed() }
        initView()
        onResizeViews()
        addEvent()
        addObservers()
        view.observeSystemWindowInsets(::onSystemInsetsChanged)
    }

    abstract fun getViewBinding(): T

    protected val isBindingActive: Boolean get() = _binding != null && isAdded

    protected fun runOnUiThread(action: () -> Unit) {
        activity?.runOnUiThread { if (isBindingActive) action() }
    }

    protected open fun onSystemInsetsChanged(systemBars: Insets, keyboard: Insets) {}

    open fun onResizeViews() {}

    open fun initView() {}

    open fun addEvent() {}

    open fun addObservers() {
    }

    private var screenStart: Long? = null

    override fun onResume() {
        super.onResume()
        // Pager children log only while RESUMED; the pager shell has no content time.
        if (this !is com.example.base.ui.fragments.onboarding.OnboardingFragment) {
            screenStart = android.os.SystemClock.elapsedRealtime()
            logScreen()
        }
    }

    override fun onPause() {
        screenStart?.let { start ->
            TrackEvent.logScreenTime(
                javaClass.simpleName,
                android.os.SystemClock.elapsedRealtime() - start
            )
        }
        screenStart = null
        super.onPause()
    }

    private fun logScreen() {
        TrackEvent.logScreenView(javaClass.simpleName)
        TrackEvent.logEventOncePerSession(javaClass.simpleName.lowercase(Locale.ROOT))
    }

    open fun onBackPressed() {
        navigateBack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        enableBackPressed = false
        _binding = null
    }
}
