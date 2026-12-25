package com.example.base.ui.dialogs

import android.content.Context
import com.example.base.databinding.DialogExitAppBinding
import com.example.base.ui.base.ui.BaseDialog

class ExitAppDialog(context: Context, val onClickExit: () -> Unit) :
    BaseDialog<DialogExitAppBinding>(context, bindingFactory = DialogExitAppBinding::inflate) {

    override fun initViews(binding: DialogExitAppBinding) {}

    override fun initActions(binding: DialogExitAppBinding) {
        binding.tvCancel.setOnClickListener {
            dismiss()
        }
        binding.tvQuit.setOnClickListener {
            dismiss()
            onClickExit()
        }
    }
}