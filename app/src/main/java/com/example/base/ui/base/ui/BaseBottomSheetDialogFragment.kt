package com.example.base.ui.base.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewbinding.ViewBinding
import com.example.base.R
import com.example.base.ui.base.extension.fitDialogSystemInsets
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

abstract class BaseBottomSheetDialogFragment<VB : ViewBinding> : BottomSheetDialogFragment() {
    private var _binding: VB? = null
    protected val binding: VB
        get() = _binding as VB

    lateinit var behavior: BottomSheetBehavior<*>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = getViewBinding(inflater, container)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (binding.root.parent.parent as ViewGroup).clipChildren = false

        initView()
        addEvent()
        addObservers()

        activity?.onBackPressedDispatcher?.addCallback(viewLifecycleOwner) {
            isEnabled = false
            dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.fitDialogSystemInsets()
        dialog?.let { mDialog ->
            mDialog.setOnShowListener {
                val bottomSheet =
                    mDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                bottomSheet?.let {
                    it.setBackgroundResource(android.R.color.transparent)
                    behavior = BottomSheetBehavior.from(it)
                    setupBehavior(behavior)
                    onShowed()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun getTheme(): Int {
        return R.style.ShareBottomSheetDialogTheme
    }

    abstract fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): VB

    open fun initView() {}

    open fun addEvent() {}

    open fun addObservers() {
    }

    open fun handleAd(isSupportAd: Boolean) {}

    protected open fun onShowed() {}

    protected open fun setupBehavior(behavior: BottomSheetBehavior<*>) {}

    fun showOnce(manager: FragmentManager, tag: String) {
        if (manager.findFragmentByTag(tag) == null) {
            show(manager, tag)
        }
    }

    fun checkBindingActive(): Boolean {
        return _binding != null &&
                viewLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    }
}