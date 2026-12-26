package com.example.base.ui.fragments.habit.onboarding

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.ViewTreeObserver
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.navOptions
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.databinding.FragmentHabitGuideBinding
import com.example.base.databinding.ItemGuideTargetBinding
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitGoal
import com.example.base.domain.habit.normalizeHabitTargets
import com.example.base.domain.habit.toggleHabitTarget
import com.example.base.firebase.TrackEvent
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.catalog.HabitPreset
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.fragments.habit.tutorial.HabitTutorialViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel

abstract class HabitGuideFragment(private val page: Int) :
    BaseFragment<FragmentHabitGuideBinding>() {
    private val model: HabitViewModel by activityViewModel()
    private val tutorial: HabitTutorialViewModel by activityViewModel()
    private val actual
        get() = if (page == 0) 1 else page

    private var selectedTargets = listOf(0)
    private var chosen = ""
    private var chosenPresetId: Int? = null
    private var customText = ""
    private var generated = false
    private var updating = false
    private var restoringViewState = true
    private var restored: Bundle? = null
    private var nativeBound = false
    private val nativeAds
        get() = (activity as? MainActivity)?.introNativeAds

    private val nativeInsetsListener = ViewTreeObserver.OnGlobalLayoutListener {
        renderIntroNative()
    }
    private val targetLabels =
        listOf(
            R.string.habit_target_health,
            R.string.habit_target_pressure,
            R.string.habit_target_new,
            R.string.habit_target_focus,
            R.string.habit_target_relationship,
            R.string.habit_target_sleep,
        )
    private val habitAdapter = HabitGuideHabitAdapter(::choosePreset)
    private val suggestions
        get() = HabitGuideCatalog.suggestions(model.profile.value.target)

    override fun getViewBinding() = FragmentHabitGuideBinding.inflate(layoutInflater)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        restored = state
        generated = state?.getBoolean("generated") ?: false
    }

    override fun onResume() {
        super.onResume()
        if (!model.profile.value.finished) {
            // IntroFragment (page 0) and WakeTimeFragment (page 1) show the same first step.
            TrackEvent.logEventOncePerSession("intro_${actual - 1}")
        }
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putBoolean(
            "generated",
            generated,
        )
        state.putIntegerArrayList(
            "targets",
            ArrayList(selectedTargets),
        )
        state.putString("choice", chosen)
        state.putString(
            "customText",
            customText,
        )
        state.putInt("preset", chosenPresetId ?: -1)
    }

    override fun initView() {
        restoringViewState = true
        val profile = model.profile.value
        if (page == 0 && profile.finished) {
            home()
            return
        }
        nativeBound = false
        binding.root.viewTreeObserver.addOnGlobalLayoutListener(nativeInsetsListener)
        if (MyApplication.instance.startupInitialized && !profile.finished)
            nativeAds?.preload(firstOpen = true)
        renderIntroNative()
        selectedTargets =
            normalizeHabitTargets(
                restored?.getIntegerArrayList("targets") ?: profile.selectedTargets,
                profile.target,
            )
        chosen = restored?.getString("choice") ?: profile.firstHabit
        chosenPresetId =
            if (restored?.containsKey("preset") == true)
                restored?.getInt("preset")?.takeIf { it > 0 }
            else profile.firstHabitPresetId
        if (actual == 4 && chosenPresetId != null && suggestions.none { it.id == chosenPresetId }) {
            chosen = ""
            chosenPresetId = null
        }
        customText = restored?.getString("customText") ?: if (chosenPresetId == null) chosen else ""
        binding.header.isVisible = actual != 6
        binding.back.isVisible = actual > 1
        binding.steps.removeAllViews()
        repeat(4) { i ->
            binding.steps.addView(
                android.view.View(requireContext()).apply {
                    setBackgroundResource(R.drawable.ch_pill_blue)
                    backgroundTintList =
                        ColorStateList.valueOf(
                            context.getColor(
                                if (i < actual) R.color.habit_accent else R.color.habit_border
                            )
                        )
                    layoutParams =
                        LinearLayout.LayoutParams(0, context.dp(5), 1f).apply {
                            marginEnd = context.dp(5)
                        }
                }
            )
        }
        binding.title.setText(
            when (actual) {
                1 -> R.string.habit_wake_title
                2 -> R.string.habit_sleep_title
                3 -> R.string.habit_target_title
                4 -> R.string.habit_habit_title
                5 -> R.string.habit_goal_title
                else -> R.string.habit_result_title
            }
        )
        binding.subtitle.setText(
            when (actual) {
                1 -> R.string.habit_wake_subtitle
                2 -> R.string.habit_sleep_subtitle
                3 -> R.string.habit_target_subtitle
                5 -> R.string.habit_goal_subtitle
                else -> R.string.habit_result_subtitle
            }
        )
        binding.subtitle.isVisible = actual != 4
        if (actual == 5) binding.subtitle.text = profile.firstHabit
        binding.scroll.isVisible = actual != 4
        binding.firstHabitList.isVisible = actual == 4
        binding.customArea.isVisible = actual == 4
        binding.time.isVisible = actual in 1..2
        binding.targets.isVisible = actual == 3
        binding.topSpace.isVisible = actual in 3..5
        binding.bottomSpace.isVisible = actual in 3..5
        val time = if (actual == 2) profile.sleep else profile.wake
        binding.hour.minValue = 0
        binding.hour.maxValue = 23
        binding.hour.value = time / 60
        binding.hour.setFormatter {
            String.format(
                java.util.Locale.getDefault(),
                "%02d",
                it,
            )
        }
        binding.minute.minValue = 0
        binding.minute.maxValue = 59
        binding.minute.value = time % 60
        binding.minute.setFormatter {
            String.format(
                java.util.Locale.getDefault(),
                "%02d",
                it,
            )
        }
        listOf(
            binding.hour,
            binding.minute,
        )
            .forEach { picker ->
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    picker.textSize = 24 * resources.displayMetrics.scaledDensity
                    picker.setTextColor(requireContext().getColor(R.color.habit_text))
                    picker.selectionDividerHeight = 1
                }
            }
        if (actual == 3) renderTargets()
        updating = true
        binding.custom.setText(customText)
        updating = false
        binding.firstHabitList.adapter = habitAdapter
        if (actual == 4) renderHabits()
        binding.goal.isVisible = actual == 5
        binding.goal.minValue = 0
        binding.goal.maxValue = 48
        binding.goal.displayedValues =
            Array(49) {
                if (it == 0) getString(R.string.habit_no_goal)
                else
                    getString(
                        R.string.habit_minutes,
                        it * 5,
                    )
            }
        binding.goal.value = (profile.goal / 5).coerceIn(0, 48)
        binding.skip.isVisible = actual == 4
        binding.restore.isVisible = actual == 1
        binding.restore.text =
            getString(R.string.flow_already_user) + "\n" + getString(R.string.flow_restore)
        renderChoice()
        if (actual == 6) {
            if (generated) result() else generate()
        }
    }

    private fun renderTargets() {
        binding.targets.removeAllViews()
        val icons = listOf(58, 16, 79, 32, 93, 46)
        val colors =
            listOf(
                R.color.habit_accent,
                R.color.ig_target_pressure,
                R.color.ig_target_new,
                R.color.ig_target_focus,
                R.color.ig_target_relationship,
                R.color.ch_color_3,
            )
        targetLabels.forEachIndexed { i, label ->
            val item = ItemGuideTargetBinding.inflate(layoutInflater, binding.targets, false)
            item.targetName.setText(label)
            item.targetIcon.setImageResource(HabitArtwork.icon(icons[i]))
            val checked = i in selectedTargets
            item.root.isSelected = checked
            item.targetSelected.isVisible = checked
            item.targetIcon.imageTintList =
                ColorStateList.valueOf(
                    requireContext().getColor(if (checked) R.color.habit_text else colors[i])
                )
            item.root.contentDescription = getString(label)
            androidx.core.view.ViewCompat.setAccessibilityDelegate(
                item.root,
                object : androidx.core.view.AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: android.view.View,
                        info: androidx.core.view.accessibility.AccessibilityNodeInfoCompat,
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.isCheckable = true
                        info.isChecked = host.isSelected
                    }
                },
            )
            item.root.layoutParams =
                GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f),
                )
                    .apply {
                        width = 0
                        height = resources.getDimensionPixelSize(R.dimen.ig_target_height)
                        bottomMargin = resources.getDimensionPixelSize(R.dimen.ref_dp_20)
                        if (i % 2 == 0)
                            marginEnd = resources.getDimensionPixelSize(R.dimen.ref_dp_15)
                    }
            item.root.setOnClickListener {
                selectedTargets = toggleHabitTarget(selectedTargets, i)
                renderTargets()
            }
            binding.targets.addView(item.root)
        }
    }

    private fun choosePreset(preset: HabitPreset) {
        chosenPresetId = preset.id
        chosen = getString(preset.name)
        binding.custom.clearFocus()
        hideKeyboard()
        renderHabits()
        renderChoice()
    }

    private fun renderHabits() {
        val colors = HabitGuideCatalog.colors
        habitAdapter.submitList(
            suggestions.mapIndexed { i, preset ->
                GuideHabitRow(
                    preset,
                    preset.id == chosenPresetId,
                    colors[i % colors.size],
                )
            }
        )
    }

    private fun renderChoice() {
        val customSelected = chosenPresetId == null && chosen.isNotBlank()
        binding.customComposer.isSelected = customSelected
        binding.customCheck.isVisible = customSelected
        binding.next.isEnabled = !model.busy.value && (actual != 4 || chosen.isNotBlank())
    }

    override fun addEvent() {
        binding.back.setOnClickListener {
            hideKeyboard()
            habitBack()
        }
        binding.next.setOnClickListener {
            hideKeyboard()
            next(false)
        }
        binding.skip.setOnClickListener {
            hideKeyboard()
            next(true)
        }
        binding.restore.setOnClickListener { habitNavigate(R.id.habitBackupFragment) }
        binding.custom.doAfterTextChanged {
            if (!updating && !restoringViewState) {
                customText = it.toString()
                chosen = customText
                chosenPresetId = null
                renderHabits()
                renderChoice()
            }
        }
        binding.custom.setOnFocusChangeListener { _, focused ->
            if (!restoringViewState && focused && customText.isNotBlank()) {
                chosen = customText
                chosenPresetId = null
                renderHabits()
                renderChoice()
            }
        }
        binding.custom.setOnEditorActionListener { _, action, _ ->
            if (action == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                hideKeyboard()
                binding.custom.clearFocus()
                true
            } else false
        }
        binding.customComposer.setOnClickListener {
            binding.custom.requestFocus()
            (requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                    as android.view.inputmethod.InputMethodManager)
                .showSoftInput(
                    binding.custom,
                    android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT,
                )
        }
    }

    override fun addObservers() {
        nativeAds?.let { ads ->
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    ads.state.collect { renderIntroNative() }
                }
            }
        }
        collect(model.busy) {
            renderChoice()
            binding.skip.isEnabled = !it
        }
        collect(model.failed) {
            if (it) {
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

    private fun next(skip: Boolean) {
        val p = model.profile.value
        when (actual) {
            1 ->
                model.saveProfile(p.copy(wake = binding.hour.value * 60 + binding.minute.value)) {
                    go(R.id.sleepFragment)
                }

            2 ->
                model.saveProfile(p.copy(sleep = binding.hour.value * 60 + binding.minute.value)) {
                    go(R.id.targetFragment)
                }

            3 ->
                model.saveProfile(
                    p.copy(
                        target = selectedTargets.first(),
                        targets = selectedTargets.toList(),
                    )
                ) {
                    go(R.id.firstHabitFragment)
                }

            4 -> {
                val name = if (skip) "" else chosen.trim()
                val preset = suggestions.find { it.id == chosenPresetId }.takeUnless { skip }
                val timed = HabitGuideCatalog.needsTimeGoal(preset)
                model.saveProfile(
                    p.copy(
                        firstHabit = name,
                        firstHabitPresetId = preset?.id,
                        goal =
                            if (timed)
                                if (preset?.goalType == HabitGoal.DURATION)
                                    preset.goal.coerceAtMost(240)
                                else 30
                            else 0,
                    )
                ) {
                    go(if (timed) R.id.goalFragment else R.id.planReadyFragment)
                }
            }

            5 ->
                model.saveProfile(p.copy(goal = binding.goal.value * 5)) {
                    go(R.id.planReadyFragment)
                }

            6 -> {
                val preset = p.firstHabitPresetId?.let(HabitPresetCatalog.byId::get)
                val template = preset?.let {
                    Habit(
                        "guide",
                        p.firstHabit,
                        created = model.now().date.toString(),
                        icon = it.icon,
                        color = HabitGuideCatalog.colorFor(p.target, it.id),
                        type = it.type,
                        days = it.days,
                        period = it.period,
                        frequency = it.frequency,
                        dayPart = it.dayPart,
                        goalType = it.goalType,
                        goal = it.goal,
                    )
                }
                model.finishGuide(template) { tutorial.begin { home() } }
            }
        }
    }

    private fun generate() {
        binding.title.setText(R.string.flow_generating)
        binding.subtitle.isVisible = false
        binding.footer.isVisible = false
        binding.generation.isVisible = true
        viewLifecycleOwner.lifecycleScope.launch {
            delay(500)
            for (value in 0..100) {
                binding.generationProgress.progress = value
                binding.percentage.text = getString(R.string.ig_percent, value)
                if (value < 100) delay(20)
            }
            delay(500)
            generated = true
            result()
        }
    }

    private fun result() {
        binding.heading.isVisible = false
        binding.body.setPadding(0, 0, 0, 0)
        binding.generation.isVisible = false
        binding.footer.isVisible = true
        binding.resultContent.isVisible = true
        binding.title.setText(R.string.habit_result_title)
        binding.options.removeAllViews()
        listOf(
            R.string.habit_result_1,
            R.string.flow_result2,
            R.string.flow_result3,
            R.string.habit_result_3,
        )
            .forEach { label ->
                binding.options.addView(
                    TextView(requireContext()).apply {
                        setText(label)
                        textSize = 15f
                        typeface =
                            androidx.core.content.res.ResourcesCompat.getFont(
                                context,
                                R.font.ref_lato_black,
                            )
                        setTextColor(context.getColor(R.color.habit_text))
                        setPadding(
                            0,
                            resources.getDimensionPixelSize(R.dimen.ig_space_small),
                            0,
                            resources.getDimensionPixelSize(R.dimen.ig_space_small),
                        )
                    }
                )
            }
        binding.next.setText(R.string.habit_start)
    }

    override fun onViewStateRestored(state: Bundle?) {
        super.onViewStateRestored(state)
        restoringViewState = false
        if (actual == 4) {
            renderHabits()
            renderChoice()
        }
    }

    private fun hideKeyboard() {
        (requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(
                binding.root.windowToken,
                0,
            )
    }

    private fun renderIntroNative() {
        if (!isBindingActive) return
        val ads = nativeAds ?: return
        val state = ads.state.value
        val keyboard =
            ViewCompat.getRootWindowInsets(binding.root)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        if (!state.available && nativeBound) {
            binding.introNativeContent.removeAllViews()
            nativeBound = false
        }
        if (
            state.available &&
            !nativeBound &&
            !keyboard &&
            viewLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            nativeBound = ads.bind(binding.introNativeContent)
        }
        val visible = !model.profile.value.finished && !keyboard && (state.loading || nativeBound)
        binding.introNativeAdContainer.isVisible = visible
        binding.introNativeContent.isVisible = visible && nativeBound
        binding.introNativeShimmer.root.isVisible = visible && state.loading
        if (visible && state.loading) binding.introNativeShimmer.root.startShimmer()
        else binding.introNativeShimmer.root.stopShimmer()
    }

    private fun go(id: Int) {
        if (isAdded) habitNavigate(id)
    }

    private fun home() {
        if (isAdded)
            habitNavigate(
                R.id.habitHomeFragment,
                null,
                navOptions { popUpTo(R.id.habit_graph) { inclusive = true } },
            )
    }

    override fun onDestroyView() {
        binding.root.viewTreeObserver.removeOnGlobalLayoutListener(nativeInsetsListener)
        binding.introNativeShimmer.root.stopShimmer()
        binding.introNativeContent.removeAllViews()
        nativeBound = false
        binding.firstHabitList.adapter = null
        super.onDestroyView()
    }
}
