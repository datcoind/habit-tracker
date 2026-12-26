package com.example.base.ui.fragments.habit.journey

import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.databinding.FragmentJourneyIntroBinding
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.appearance.ReferenceAssets
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class JourneyIntroFragment : BaseFragment<FragmentJourneyIntroBinding>() {
    private val model: JourneyViewModel by activityViewModel()
    private val journeyId
        get() = requireArguments().getInt("journeyId")

    private var joining = false

    override fun getViewBinding() = FragmentJourneyIntroBinding.inflate(layoutInflater)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        joining = state?.getBoolean("joining") ?: false
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putBoolean("joining", joining)
    }

    override fun initView() {
        render()
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
        binding.join.setOnClickListener {
            joining = true
            model.join(journeyId)
        }
    }

    override fun addObservers() {
        collect(model.catalog) { render() }
        collect(model.busy) {
            binding.join.isEnabled = !it
        }
        collect(model.progress) {
            if (joining && it.any { p -> p.journeyId == journeyId }) {
                joining = false
                habitNavigate(
                    R.id.journeyDetailFragment,
                    bundleOf("journeyId" to journeyId),
                    androidx.navigation.navOptions {
                        popUpTo(R.id.journeyIntroFragment) {
                            inclusive = true
                        }
                    },
                )
            }
        }
        collect(model.error) {
            if (it) {
                joining = false
                com.google.android.material.snackbar.Snackbar.make(
                        binding.root,
                        R.string.habit_save_error,
                        com.google.android.material.snackbar.Snackbar.LENGTH_LONG,
                    )
                    .show()
                model.clearError()
            }
        }
    }

    private fun render() {
        if (!isBindingActive) return
        val j = model.catalog.value.find { it.id == journeyId } ?: return
        binding.coverTitle.text = j.title
        binding.description.text = j.description
        Glide.with(this).load(ReferenceAssets.drawable(j.image)).into(binding.cover)
        binding.join.isVisible = arguments?.getBoolean("overviewOnly") != true
        binding.keys.removeAllViews()
        j.keyResults.forEachIndexed { index, label ->
            binding.keys.addView(
                LinearLayout(requireContext()).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(
                        0,
                        context.dp(8),
                        context.dp(8),
                        context.dp(8),
                    )
                    layoutParams =
                        GridLayout.LayoutParams(
                                GridLayout.spec(GridLayout.UNDEFINED),
                                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                            )
                            .apply { width = 0 }
                    addView(
                        ImageView(context).apply {
                            setImageResource(HabitArtwork.icon(keyIcon(label)))
                            imageTintList =
                                android.content.res.ColorStateList.valueOf(
                                    context.getColor(R.color.habit_text)
                                )
                            setBackgroundResource(R.drawable.ref_bg_card)
                            setPadding(context.dp(6), context.dp(6), context.dp(6), context.dp(6))
                        },
                        LinearLayout.LayoutParams(context.dp(36), context.dp(36)),
                    )
                    addView(
                        body(label),
                        LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = context.dp(12) },
                    )
                }
            )
        }
        binding.expectations.removeAllViews()
        j.expectations.forEach { label ->
            binding.expectations.addView(
                body(label).apply {
                    val check =
                        androidx.appcompat.content.res.AppCompatResources.getDrawable(
                                context,
                                R.drawable.ref_ic_icon_journey_introitem,
                            )
                            ?.mutate()
                    check?.setTint(context.getColor(R.color.habit_accent))
                    check?.setBounds(
                        0,
                        0,
                        context.dp(18),
                        context.dp(18),
                    )
                    setCompoundDrawablesRelative(check, null, null, null)
                    compoundDrawablePadding = context.dp(12)
                    setPadding(0, context.dp(8), 0, context.dp(8))
                }
            )
        }
        binding.stages.removeAllViews()
        listOf(
                Triple(
                    R.string.flow_days_1,
                    R.string.flow_stage1,
                    R.string.flow_stage1_desc,
                ),
                Triple(R.string.flow_days_2, R.string.flow_stage2, R.string.flow_stage2_desc),
                Triple(R.string.flow_days_3, R.string.flow_stage3, R.string.flow_stage3_desc),
                Triple(R.string.flow_stage4, R.string.flow_stage4, R.string.flow_stage4_desc),
            )
            .forEachIndexed { index, stage ->
                binding.stages.addView(
                    body(getString(stage.first)).apply {
                        setTextColor(context.getColor(R.color.habit_text))
                        setPadding(
                            0,
                            context.dp(16),
                            0,
                            context.dp(8),
                        )
                        setCompoundDrawablesRelativeWithIntrinsicBounds(
                            listOf(
                                R.drawable.ref_ic_icon_journeystg_adapt,
                                R.drawable.ref_ic_icon_journeystg_build,
                                R.drawable.ref_ic_icon_journeystg_solid,
                                R.drawable.ref_ic_icon_journeystg_finish,
                            )[index],
                            0,
                            0,
                            0,
                        )
                        compoundDrawablePadding = context.dp(12)
                    }
                )
                if (index < 3)
                    binding.stages.addView(
                        body(getString(stage.second)).apply {
                            typeface =
                                androidx.core.content.res.ResourcesCompat.getFont(
                                    context,
                                    R.font.ref_montserrat_extra_bold,
                                )
                            setPadding(context.dp(32), 0, 0, context.dp(8))
                        }
                    )
                binding.stages.addView(
                    body(getString(stage.third)).apply {
                        setPadding(
                            context.dp(32),
                            0,
                            0,
                            context.dp(20),
                        )
                        setTextColor(context.getColor(R.color.habit_muted))
                    }
                )
            }
    }

    private fun keyIcon(label: String): Int {
        val text = label.lowercase(java.util.Locale.ROOT)
        return when {
            listOf("bmi", "weight", "obesity").any(text::contains) -> 67
            listOf("sleep", "insomnia", "schedule").any(text::contains) -> 46
            listOf("blood", "diabetes", "insulin").any(text::contains) -> 102
            listOf("heart", "cardiorespiratory").any(text::contains) -> 58
            listOf("social", "interaction", "loneliness").any(text::contains) -> 93
            listOf("stress", "pain", "anxiety", "tension").any(text::contains) -> 16
            listOf("attention", "potential", "proactive", "self-control").any(text::contains) -> 32
            listOf("time", "done", "productive").any(text::contains) -> 76
            else -> 79
        }
    }

    private fun body(value: String) =
        TextView(requireContext()).apply {
            text = value
            textSize = 14f
            setTextColor(context.getColor(R.color.habit_text))
            typeface =
                androidx.core.content.res.ResourcesCompat.getFont(
                    context,
                    R.font.ref_montserrat_medium,
                )
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
}
