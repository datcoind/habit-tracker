package com.example.base.ui.dialogs

import android.content.Context
import com.example.base.databinding.DialogThanksFeedbackBinding
import com.example.base.ui.base.ui.BaseDialog

class ThanksFeedbackDialog(context: Context) : BaseDialog<DialogThanksFeedbackBinding>(
    context,
    bindingFactory = DialogThanksFeedbackBinding::inflate
) {

    override fun initViews(binding: DialogThanksFeedbackBinding) {}

    override fun initActions(binding: DialogThanksFeedbackBinding) {
        binding.tvSure.setOnClickListener {
            dismiss()
        }
    }
}