package com.example.base.ui.dialogs

import android.content.Context
import com.example.base.R
import com.example.base.databinding.DialogFeedbackBinding
import com.example.base.ui.base.extension.goneView
import com.example.base.ui.base.extension.visibleView
import com.example.base.ui.base.ui.BaseDialog

class FeedbackDialog(context: Context, val onClickGiveFeedback: () -> Unit) :
    BaseDialog<DialogFeedbackBinding>(context, bindingFactory = DialogFeedbackBinding::inflate) {


    override fun initViews(binding: DialogFeedbackBinding) {
        binding.tvSubmit.alpha = 0.5f
        binding.tvSubmit.isEnabled = false
    }

    override fun initActions(binding: DialogFeedbackBinding) {
        binding.ivFeedback1.setOnClickListener {
            unselect()
            binding.ivFeedback1.setImageResource(R.drawable.ic_checkbox_feedback_selected)
            onCheckFeedback()
        }
        binding.ivFeedback2.setOnClickListener {
            unselect()
            binding.ivFeedback2.setImageResource(R.drawable.ic_checkbox_feedback_selected)
            onCheckFeedback()
        }
        binding.ivFeedback3.setOnClickListener {
            unselect()
            binding.ivFeedback3.setImageResource(R.drawable.ic_checkbox_feedback_selected)
            onCheckFeedback()
        }
        binding.ivFeedback4.setOnClickListener {
            unselect()
            binding.ivFeedback4.setImageResource(R.drawable.ic_checkbox_feedback_selected)
            onCheckFeedback()
        }
        binding.ivFeedback5.setOnClickListener {
            unselect()
            binding.ivFeedback5.setImageResource(R.drawable.ic_checkbox_feedback_selected)
            binding.edtFeedback.visibleView()
            onCheckFeedback()
        }
        binding.tvSubmit.setOnClickListener {
            dismiss()
            onClickGiveFeedback()
        }
        binding.tvLater.setOnClickListener {
            dismiss()
        }
    }

    private fun unselect() {
        binding.ivFeedback1.setImageResource(R.drawable.ic_checkbox_feedback)
        binding.ivFeedback2.setImageResource(R.drawable.ic_checkbox_feedback)
        binding.ivFeedback3.setImageResource(R.drawable.ic_checkbox_feedback)
        binding.ivFeedback4.setImageResource(R.drawable.ic_checkbox_feedback)
        binding.ivFeedback5.setImageResource(R.drawable.ic_checkbox_feedback)
        binding.edtFeedback.goneView()
    }

    private fun onCheckFeedback() {
        binding.tvSubmit.alpha = 1f
        binding.tvSubmit.isEnabled = true
    }
}