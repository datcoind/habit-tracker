package com.example.base.ui.base.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewbinding.ViewBinding
import com.example.base.ui.base.extension.applySystemWindowInsets
import com.example.base.utils.LanguageUtils

abstract class BaseActivity<T : ViewBinding> : AppCompatActivity() {
    protected lateinit var binding: T
    private var fullBleedContent = false

    protected fun setFullBleedContent(enabled: Boolean) {
        if (fullBleedContent == enabled) return
        fullBleedContent = enabled
        setAppearanceLightBars(
            this,
            !enabled && isLightStatusBar(),
            !enabled && isLightNavigationBar()
        )
        ViewCompat.requestApplyInsets(binding.root)
    }

    // --- Activity lifecycle ---
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageUtils.setLocale(this)
        initBinding()

        applyEdgeToEdge()
        setContentView(binding.root)
        initSystemInsets()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                this@BaseActivity.handleOnBackPressed()
            }
        })

        initView()
        onResizeViews()
        addEvent()
        addObserver()
    }

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onStart() {
        super.onStart()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    override fun onResume() {
        super.onResume()
        setAppearanceLightBars(
            this,
            !fullBleedContent && isLightStatusBar(),
            !fullBleedContent && isLightNavigationBar()
        )
        // Restore normal system bars when returning from full-screen ad activities.
        WindowCompat.getInsetsController(window, window.decorView)
            .show(WindowInsetsCompat.Type.systemBars())
        ViewCompat.requestApplyInsets(binding.root)
    }

    override fun attachBaseContext(newBase: Context) {
        val localeUpdatedContext = LanguageUtils.setLocale(newBase)
        super.attachBaseContext(localeUpdatedContext)
    }

    protected open fun initBinding() {
        binding = createBinding()
    }

    open fun initView() {}

    open fun onResizeViews() {}

    protected open fun addEvent() {}

    protected open fun addObserver() {}

    abstract fun createBinding(): T

    // --- Overridable hooks ---
    protected open fun isLightStatusBar(): Boolean = false

    protected open fun isLightNavigationBar(): Boolean = false

    protected open fun handleOnBackPressed() {
        finish()
    }

    protected open fun onSystemInsetsChanged(systemBars: Insets, keyboard: Insets) {
        // Default implementation does nothing
    }

    // --- UI setup ---
    private fun applyEdgeToEdge() {
        WindowCompat.enableEdgeToEdge(window)
        setAppearanceLightBars(this, isLightStatusBar(), isLightNavigationBar())
    }

    private fun setAppearanceLightBars(
        activity: Activity,
        lightStatusBar: Boolean,
        lightNavigationBar: Boolean
    ) {
        val window = activity.window ?: return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = lightStatusBar
        controller.isAppearanceLightNavigationBars = lightNavigationBar
    }

    private fun initSystemInsets() {
        binding.root.applySystemWindowInsets(
            fullBleed = { fullBleedContent },
            onInsetsChanged = ::onSystemInsetsChanged
        )
    }
}
