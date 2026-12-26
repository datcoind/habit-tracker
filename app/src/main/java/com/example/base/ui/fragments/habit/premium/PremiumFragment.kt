package com.example.base.ui.fragments.habit.premium

import android.widget.Toast
import androidx.core.view.isVisible
import com.example.base.R
import com.example.base.databinding.FragmentPremiumBinding
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.habitBack
import com.google.android.material.snackbar.Snackbar
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

class PremiumFragment : BaseFragment<FragmentPremiumBinding>() {
    private val model: PremiumViewModel by viewModel()
    private var purchaseRequested = false

    override fun getViewBinding() = FragmentPremiumBinding.inflate(layoutInflater)

    override fun initView() {
        val formatter =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN")).apply {
                currency = Currency.getInstance("VND")
                maximumFractionDigits = 0
            }
        binding.price.text = getString(R.string.premium_price, formatter.format(199_000))
    }

    override fun addEvent() {
        binding.close.setOnClickListener { habitBack() }
        binding.buy.setOnClickListener {
            purchaseRequested = true
            model.buy()
        }
    }

    override fun addObservers() {
        collect(model.active) { active ->
            render()
            if (active && purchaseRequested) {
                purchaseRequested = false
                Toast.makeText(requireContext(), R.string.premium_success, Toast.LENGTH_SHORT)
                    .show()
                habitBack()
            }
        }
        collect(model.busy) { render() }
        collect(model.failed) {
            if (it)
                Snackbar.make(binding.root, R.string.premium_failure, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun render() {
        binding.buy.isEnabled = !model.active.value && !model.busy.value
        binding.buy.alpha = if (model.busy.value) 0.6f else 1f
        binding.buyTitle.setText(
            if (model.active.value) R.string.premium_active else R.string.premium_continue
        )
        binding.price.isVisible = !model.active.value
        binding.buy.contentDescription =
            listOf(binding.buyTitle.text, binding.price.text.takeIf { binding.price.isVisible })
                .filterNotNull()
                .joinToString(". ")
    }
}
