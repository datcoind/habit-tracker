package com.example.base.ui.fragments.ads

import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder
import com.ads.network.switching.AdEvents
import com.ads.network.switching.AdFailure
import com.ads.network.switching.AdFormat
import com.ads.network.switching.AdLoadListener
import com.ads.network.switching.AdNetwork
import com.ads.network.switching.AdRequestCancellation
import com.ads.network.switching.EarnedReward
import com.ads.network.switching.LoadedAd
import com.example.base.R
import com.example.base.ads.network.AppNetworkAds
import com.example.base.databinding.FragmentAdNetworkBinding
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.habitBack
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class AdNetworkFragment : BaseFragment<FragmentAdNetworkBinding>() {
    private val model: AdNetworkViewModel by viewModel()
    private val ads: AppNetworkAds by inject()
    private val networks = AdNetwork.entries
    private var formats = emptyList<AdFormat>()
    private var preview: LoadedAd? = null
    private var request: AdRequestCancellation? = null

    override fun getViewBinding() = FragmentAdNetworkBinding.inflate(layoutInflater)

    override fun initView() {
        binding.networkSelector.adapter =
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                networks.map { it.key },
            )
        binding.networkSelector.setSelection(
            networks.indexOfFirst { it.key == model.selection.value.selected }.coerceAtLeast(0)
        )
        refreshFormats()
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
        binding.networkSelector.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) {}

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long,
                ) {
                    val network = networks[position]
                    if (
                        model.selection.value.selected != network.key && !model.select(network.key)
                    ) {
                        binding.networkStatus.setText(R.string.ads_busy)
                        binding.networkSelector.setSelection(
                            networks.indexOfFirst { it.key == model.selection.value.selected }
                        )
                    } else {
                        preview?.close()
                        preview = null
                        binding.previewAds.removeAllViews()
                        refreshFormats()
                    }
                }
            }
        binding.enableNetworkAds.setOnCheckedChangeListener { _, enabled ->
            if (enabled != model.selection.value.enabled) model.setEnabled(enabled)
        }
        binding.loadAdButton.setOnClickListener { loadConfiguredAd() }
        binding.privacyButton.setOnClickListener {
            ads.privacyOptions(requireActivity()) {
                if (isBindingActive) binding.networkStatus.setText(R.string.ads_loaded)
            }
        }
    }

    override fun addObservers() {
        collect(model.selection) { state ->
            binding.enableNetworkAds.isChecked = state.enabled
            binding.networkStatus.text = getString(R.string.ads_ready, state.selected)
        }
    }

    private fun refreshFormats() {
        val network = AdNetwork.fromKey(model.selection.value.selected) ?: AdNetwork.GMA_NEXTGEN
        formats = network.formats.sortedBy { it.ordinal }
        binding.formatSelector.adapter =
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                formats.map { it.name },
            )
    }

    private fun loadConfiguredAd() {
        if (!model.selection.value.enabled) {
            binding.networkStatus.setText(R.string.ads_disabled)
            return
        }
        if (ads.router.selectedNetwork == AdNetwork.META) {
            binding.networkStatus.setText(R.string.ads_meta_bidding)
            return
        }
        val format = formats.getOrNull(binding.formatSelector.selectedItemPosition) ?: return
        val selected = model.selection.value.selected
        request?.cancel()
        preview?.close()
        binding.previewAds.removeAllViews()
        binding.networkStatus.setText(R.string.ads_loading)
        ads.gatherConsent(requireActivity()) { allowed ->
            if (!isBindingActive || selected != model.selection.value.selected) return@gatherConsent
            if (!allowed) {
                binding.networkStatus.setText(R.string.ads_no_consent)
                return@gatherConsent
            }
            request =
                ads.load(
                    requireActivity(),
                    viewLifecycleOwner,
                    ads.placement("preview_${format.name.lowercase()}", format),
                    object : AdEvents {
                        override fun onClosed() {
                            if (isBindingActive) binding.networkStatus.setText(R.string.ads_closed)
                        }

                        override fun onShowFailed(failure: AdFailure) {
                            if (isBindingActive)
                                binding.networkStatus.text =
                                    getString(R.string.ads_failed, failure.message)
                        }

                        override fun onReward(reward: EarnedReward) {
                            if (isBindingActive)
                                binding.networkStatus.text =
                                    getString(R.string.ads_reward, reward.amount, reward.type)
                        }
                    },
                    object : AdLoadListener {
                        override fun onFailure(failure: AdFailure) {
                            if (isBindingActive)
                                binding.networkStatus.text =
                                    getString(R.string.ads_failed, failure.message)
                        }

                        override fun onLoaded(ad: LoadedAd) {
                            if (!isBindingActive) {
                                ad.close()
                                return
                            }
                            preview = ad
                            binding.networkStatus.setText(R.string.ads_loaded)
                            when (format) {
                                AdFormat.BANNER ->
                                    ad.bannerView()?.let { binding.previewAds.addView(it) }

                                AdFormat.NATIVE ->
                                    ad.render(UnifiedNativeAdViewBinder(requireContext()))?.let {
                                        binding.previewAds.addView(it)
                                    }

                                else -> ad.show(requireActivity())
                            }
                        }
                    },
                )
        }
    }

    override fun onDestroyView() {
        request?.cancel()
        preview?.close()
        request = null
        preview = null
        super.onDestroyView()
    }
}
