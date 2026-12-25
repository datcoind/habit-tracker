package com.example.base.ui.dialogs

import android.content.Context
import com.example.base.databinding.DialogRateAppBinding
import com.example.base.ui.base.ui.BaseDialog
import com.example.base.utils.OpenUtils

class RateAppDialog(context: Context) :
    BaseDialog<DialogRateAppBinding>(context, bindingFactory = DialogRateAppBinding::inflate) {
    override fun initViews(binding: DialogRateAppBinding) {
        binding.simpleRatingBar.rating = 5f
    }

    override fun initActions(binding: DialogRateAppBinding) {
        binding.tvLater.setOnClickListener {
            dismiss()
        }
        binding.tvSubmit.setOnClickListener {
            dismiss()
            val star = binding.simpleRatingBar.rating
            if (star < 4) {
                val dialogFeedback = FeedbackDialog(context, onClickGiveFeedback = {
                    val dialog = ThanksFeedbackDialog(context)
                    dialog.show()
                })
                dialogFeedback.show()
            } else {
                OpenUtils.openMarket(context, context.packageName)
            }
        }
    }
}