package com.example.base.ui.dialog.ads

import android.content.Context
import android.view.ViewGroup
import com.example.base.R
import com.example.base.databinding.DialogHabitAdLoadingBinding
import com.example.base.ui.base.ui.BaseDialog

/** Same fullscreen loading-dialog presentation as ads/LoadingAdsDialog, SDK-independent. */
class AdLoadingDialog(context: Context) : BaseDialog<DialogHabitAdLoadingBinding>(
    context, R.style.HabitAdLoadingDialog,
    { DialogHabitAdLoadingBinding.inflate(it) }
) {
    override fun initViews(binding: DialogHabitAdLoadingBinding) {
        setCancelable(false)
        setCanceledOnTouchOutside(false)
    }

    override fun initActions(binding: DialogHabitAdLoadingBinding) = Unit

    override fun onStart() {
        super.onStart()
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }
}
