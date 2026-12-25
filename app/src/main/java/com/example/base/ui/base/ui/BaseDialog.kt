package com.example.base.ui.base.ui

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.viewbinding.ViewBinding
import com.example.base.R
import com.example.base.ui.base.extension.fitDialogSystemInsets

abstract class BaseDialog<B : ViewBinding>(
    context: Context,
    dlStyle: Int = R.style.DialogSize85,
    val bindingFactory: (LayoutInflater) -> B,
) : Dialog(context, dlStyle) {

    val binding by lazy {
        bindingFactory(layoutInflater)
    }

    init {
        window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setGravity(Gravity.CENTER)
        }
    }

    protected abstract fun initViews(binding: B)
    protected abstract fun initActions(binding: B)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(binding.root)
        window?.fitDialogSystemInsets()
        initViews(binding)
        initActions(binding)
    }


    protected fun hideKeyboard(view: View) = runCatching {
        val inputManager: InputMethodManager =
            context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        inputManager.hideSoftInputFromWindow(view.windowToken, InputMethodManager.HIDE_NOT_ALWAYS)
    }
}