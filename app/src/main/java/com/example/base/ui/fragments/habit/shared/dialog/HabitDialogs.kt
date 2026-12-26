package com.example.base.ui.fragments.habit.shared.dialog

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.CompoundButton
import android.widget.DatePicker
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TimePicker
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.base.R
import com.example.base.databinding.DialogHabitAlertBinding
import com.example.base.databinding.DialogHabitCelebrationBinding
import com.example.base.databinding.DialogHabitPickerBinding
import com.example.base.ui.base.ui.BaseBottomSheetDialogFragment
import com.example.base.ui.base.ui.BaseDialogFragment
import com.example.base.ui.fragments.habit.appearance.ReferenceAssets
import com.example.base.ui.fragments.habit.shared.layout.dp
import java.time.LocalDate
import java.time.ZoneId

/**
 * The hosting Fragment handles results after recreation; dialogs never retain a screen callback.
 */
internal interface HabitDialogHost {
    fun onHabitDialogResult(key: String, result: Bundle)

    fun onHabitDialogCancelled(key: String) {}
}

internal object HabitDialogs {
    fun confirm(
        host: Fragment,
        key: String,
        title: Int,
        message: Int,
        positive: Int = android.R.string.ok,
        destructive: Boolean = false,
        data: Bundle = Bundle(),
        negative: Int = R.string.habit_cancel,
    ) =
        alert(
            host,
            key,
            host.getString(title),
            host.getString(message),
            positive,
            negative,
            destructive,
            data,
        )

    fun alert(
        host: Fragment,
        key: String,
        title: String,
        message: String,
        positive: Int = android.R.string.ok,
        negative: Int = 0,
        destructive: Boolean = false,
        data: Bundle = Bundle(),
    ) {
        HabitAlertDialog()
            .apply {
                arguments =
                    bundleOf(
                        "key" to key,
                        "title" to title,
                        "message" to message,
                        "positive" to positive,
                        "negative" to negative,
                        "destructive" to destructive,
                        "data" to data,
                    )
            }
            .showOnce(host.childFragmentManager, "habitAlert")
    }

    fun choice(
        host: Fragment,
        key: String,
        title: Int,
        labels: List<String>,
        selected: Int,
        data: Bundle = Bundle(),
    ) =
        picker(
            host,
            key,
            title,
            "choice",
            bundleOf("labels" to labels.toTypedArray(), "value" to selected, "data" to data),
        )

    fun multiple(
        host: Fragment,
        key: String,
        title: Int,
        labels: List<String>,
        mask: Int,
        data: Bundle = Bundle(),
    ) =
        picker(
            host,
            key,
            title,
            "multiple",
            bundleOf("labels" to labels.toTypedArray(), "value" to mask, "data" to data),
        )

    fun number(host: Fragment, key: String, title: Int, value: Int, max: Int) =
        picker(host, key, title, "number", bundleOf("value" to value, "max" to max))

    fun duration(host: Fragment, key: String, title: Int, minutes: Int) =
        picker(host, key, title, "duration", bundleOf("value" to minutes))

    fun date(host: Fragment, key: String, title: Int, value: LocalDate, min: LocalDate? = null) =
        picker(
            host,
            key,
            title,
            "date",
            bundleOf("date" to value.toString(), "minDate" to min?.toString()),
        )

    fun time(host: Fragment, key: String, title: Int, minute: Int) =
        picker(host, key, title, "time", bundleOf("value" to minute))

    fun input(host: Fragment, key: String, title: Int, hint: Int) =
        picker(host, key, title, "input", bundleOf("hint" to hint))

    private fun picker(host: Fragment, key: String, title: Int, mode: String, data: Bundle) {
        HabitPickerDialog()
            .apply {
                arguments =
                    Bundle(data).apply {
                        putString("key", key)
                        putInt("title", title)
                        putString(
                            "mode",
                            mode,
                        )
                    }
            }
            .showOnce(host.childFragmentManager, "habitPicker")
    }
}

class HabitAlertDialog : BaseDialogFragment<DialogHabitAlertBinding>() {
    override fun onCancel(dialog: android.content.DialogInterface) {
        (parentFragment as? HabitDialogHost)?.onHabitDialogCancelled(
            requireArguments().getString("key")!!
        )
        super.onCancel(dialog)
    }

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        DialogHabitAlertBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, state: Bundle?) {
        isCancel = true
        super.onViewCreated(view, state)
        val args = requireArguments()
        binding.title.text = args.getString("title")
        binding.message.text = args.getString("message")
        binding.cancel.isVisible = args.getInt("negative") != 0
        if (binding.cancel.isVisible) binding.cancel.setText(args.getInt("negative"))
        binding.confirm.setText(args.getInt("positive"))
        if (args.getBoolean("destructive"))
            binding.confirm.setTextColor(requireContext().getColor(R.color.ref_red))
        binding.cancel.setOnClickListener {
            (parentFragment as? HabitDialogHost)?.onHabitDialogCancelled(
                requireArguments().getString("key")!!
            )
            dismiss()
        }
        binding.confirm.setOnClickListener {
            val host = parentFragment as? HabitDialogHost
            dismissNow()
            host?.onHabitDialogResult(
                args.getString("key")!!,
                args.getBundle("data") ?: Bundle(),
            )
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog?.window?.setDimAmount(.6f)
        val actionMax = (resources.displayMetrics.widthPixels - requireContext().dp(96)) / 2
        binding.cancel.maxWidth = actionMax
        binding.confirm.maxWidth = actionMax
        binding.root.post {
            if (isAdded && view != null) {
                val maximum = (resources.displayMetrics.heightPixels * .8f).toInt()
                if (binding.root.height > maximum) {
                    binding.root.layoutParams =
                        binding.root.layoutParams.apply {
                            height = maximum
                        }
                    binding.scroll.layoutParams =
                        (binding.scroll.layoutParams as LinearLayout.LayoutParams).apply {
                            height = 0
                            weight = 1f
                        }
                }
            }
        }
    }

    override fun measureWindow() {
        dialog
            ?.window
            ?.setLayout(
                (resources.displayMetrics.widthPixels - requireContext().dp(64)).coerceAtMost(
                    requireContext().dp(420)
                ),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
    }
}

class HabitPickerDialog : BaseBottomSheetDialogFragment<DialogHabitPickerBinding>() {
    override fun getTheme() = R.style.HabitSheetTheme

    override fun onCancel(dialog: android.content.DialogInterface) {
        (parentFragment as? HabitDialogHost)?.onHabitDialogCancelled(
            requireArguments().getString("key")!!
        )
        super.onCancel(dialog)
    }

    private var value = 0
    private var selectedDate: LocalDate = LocalDate.now()
    private var typed = ""
    private var number: NumberPicker? = null
    private var durationHours: NumberPicker? = null
    private var durationMinutes: NumberPicker? = null
    private var time: TimePicker? = null
    private var date: DatePicker? = null
    private var input: EditText? = null
    private val mode
        get() = requireArguments().getString("mode")!!

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        DialogHabitPickerBinding.inflate(inflater, container, false)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        value = state?.getInt("value") ?: requireArguments().getInt("value")
        selectedDate =
            LocalDate.parse(
                state?.getString("date")
                    ?: requireArguments().getString("date")
                    ?: LocalDate.now().toString()
            )
        typed = state?.getString("text").orEmpty()
    }

    override fun onSaveInstanceState(state: Bundle) {
        readControls()
        super.onSaveInstanceState(state)
        state.putInt(
            "value",
            value,
        )
        state.putString("date", selectedDate.toString())
        state.putString("text", typed)
    }

    override fun initView() {
        binding.title.setText(requireArguments().getInt("title"))
        val c = requireContext()
        val content: View =
            when (mode) {
                "choice" ->
                    NumberPicker(c).apply {
                        val labels = requireArguments().getStringArray("labels")!!
                        minValue = 0
                        maxValue = labels.lastIndex
                        displayedValues = labels
                        value = this@HabitPickerDialog.value.coerceIn(0, maxValue)
                        wrapSelectorWheel = false
                        number = this
                        layoutParams =
                            FrameLayout.LayoutParams(
                                -2,
                                c.resources.getDimensionPixelSize(R.dimen.hd_picker_height),
                                Gravity.CENTER_HORIZONTAL,
                            )
                    }

                "multiple" ->
                    LinearLayout(c).apply {
                        orientation = LinearLayout.VERTICAL
                        requireArguments().getStringArray("labels")!!.forEachIndexed { i, label ->
                            val row =
                                androidx.appcompat.widget.AppCompatCheckBox(c).apply {
                                    text = label
                                    textSize = 15f
                                    setTextColor(c.getColor(R.color.habit_text))
                                    typeface =
                                        androidx.core.content.res.ResourcesCompat.getFont(
                                            c,
                                            R.font.ref_montserrat_medium,
                                        )
                                    buttonDrawable =
                                        androidx.appcompat.content.res.AppCompatResources
                                            .getDrawable(
                                                c,
                                                R.drawable.ri_tick,
                                            )
                                    buttonTintList = null
                                    compoundDrawablePadding = c.dp(12)
                                    minHeight = c.dp(52)
                                    setPaddingRelative(
                                        c.dp(4),
                                        c.dp(8),
                                        c.dp(4),
                                        c.dp(8),
                                    )
                                    isChecked =
                                        if (mode == "choice") value == i
                                        else value and (1 shl i) != 0
                                    tag = i
                                }
                            row.setOnClickListener {
                                value =
                                    if (mode == "choice") i
                                    else if (row.isChecked) value or (1 shl i)
                                    else value and (1 shl i).inv()
                                if (mode == "choice")
                                    for (j in 0 until childCount) (getChildAt(j) as CompoundButton)
                                        .isChecked = j == value
                                binding.save.isEnabled = mode != "multiple" || value != 0
                            }
                            addView(row, LinearLayout.LayoutParams(-1, -2))
                        }
                    }

                "number" ->
                    NumberPicker(c).apply {
                        minValue = 1
                        maxValue = requireArguments().getInt("max")
                        value = this@HabitPickerDialog.value.coerceIn(1, maxValue)
                        wrapSelectorWheel = false
                        number = this
                        layoutParams =
                            FrameLayout.LayoutParams(
                                -2,
                                c.resources.getDimensionPixelSize(R.dimen.hd_picker_height),
                                Gravity.CENTER_HORIZONTAL,
                            )
                    }

                "duration" ->
                    LinearLayout(c).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        val hours =
                            NumberPicker(c).apply {
                                minValue = 0
                                maxValue = 24
                                value = this@HabitPickerDialog.value / 60
                                wrapSelectorWheel = false
                                setFormatter { getString(R.string.catalog_hours, it) }
                            }
                        val minutes =
                            NumberPicker(c).apply {
                                minValue = 0
                                maxValue = 59
                                value = this@HabitPickerDialog.value % 60
                                wrapSelectorWheel = false
                                setFormatter { getString(R.string.ch_minutes, it) }
                            }

                        fun changed() {
                            if (hours.value == 24) minutes.value = 0
                            minutes.isEnabled = hours.value < 24
                            binding.save.isEnabled = hours.value > 0 || minutes.value > 0
                        }
                        hours.setOnValueChangedListener { _, _, _ -> changed() }
                        minutes.setOnValueChangedListener { _, _, _ -> changed() }
                        durationHours = hours
                        durationMinutes = minutes
                        addView(
                            hours,
                            LinearLayout.LayoutParams(
                                0,
                                c.resources.getDimensionPixelSize(R.dimen.hd_picker_height),
                                1f,
                            ),
                        )
                        addView(
                            minutes,
                            LinearLayout.LayoutParams(
                                0,
                                c.resources.getDimensionPixelSize(R.dimen.hd_picker_height),
                                1f,
                            ),
                        )
                        changed()
                    }

                "time" ->
                    (layoutInflater.inflate(
                            R.layout.view_habit_time_picker,
                            binding.content,
                            false,
                        ) as TimePicker)
                        .apply {
                            setIs24HourView(android.text.format.DateFormat.is24HourFormat(c))
                            hour = value / 60
                            minute = value % 60
                            time = this
                        }

                "date" ->
                    DatePicker(c).apply {
                        init(
                            selectedDate.year,
                            selectedDate.monthValue - 1,
                            selectedDate.dayOfMonth,
                        ) { _, y, m, d ->
                            selectedDate = LocalDate.of(y, m + 1, d)
                        }
                        requireArguments().getString("minDate")?.let {
                            minDate =
                                LocalDate.parse(it)
                                    .atStartOfDay(ZoneId.systemDefault())
                                    .toInstant()
                                    .toEpochMilli()
                        }
                        date = this
                    }

                else ->
                    EditText(c).apply {
                        setHint(requireArguments().getInt("hint"))
                        setText(typed)
                        minLines = 4
                        maxLines = 8
                        inputType =
                            android.text.InputType.TYPE_CLASS_TEXT or
                                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                        filters = arrayOf(android.text.InputFilter.LengthFilter(4000))
                        setTextColor(c.getColor(R.color.habit_text))
                        setHintTextColor(c.getColor(R.color.habit_muted))
                        setPadding(c.dp(12), c.dp(12), c.dp(12), c.dp(12))
                        input = this
                    }
            }
        binding.content.addView(content)
        binding.cancel.setOnClickListener {
            (parentFragment as? HabitDialogHost)?.onHabitDialogCancelled(
                requireArguments().getString("key")!!
            )
            dismiss()
        }
        binding.save.setOnClickListener {
            readControls()
            if (mode == "input" && typed.isBlank()) {
                input?.error = getString(R.string.habit_required)
                return@setOnClickListener
            }
            if (mode == "multiple" && value == 0) return@setOnClickListener
            val result =
                Bundle(requireArguments().getBundle("data") ?: Bundle()).apply {
                    putInt(
                        "value",
                        value,
                    )
                    putString("date", selectedDate.toString())
                    putString("text", typed)
                }
            val host = parentFragment as? HabitDialogHost
            val key = requireArguments().getString("key")!!
            dismissNow()
            host?.onHabitDialogResult(
                key,
                result,
            )
        }
    }

    private fun readControls() {
        durationHours?.let { h ->
            h.clearFocus()
            durationMinutes?.let { m ->
                m.clearFocus()
                value = (h.value * 60 + m.value).coerceIn(1, 1440)
            }
        }
        number?.let {
            it.clearFocus()
            value = it.value
        }
        time?.let {
            it.clearFocus()
            value = it.hour * 60 + it.minute
        }
        date?.let {
            it.clearFocus()
            selectedDate = LocalDate.of(it.year, it.month + 1, it.dayOfMonth)
        }
        input?.let { typed = it.text.toString() }
    }

    override fun onStart() {
        super.onStart()
        val sheet =
            dialog?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?: return
        sheet.setBackgroundResource(android.R.color.transparent)
        val behavior = com.google.android.material.bottomsheet.BottomSheetBehavior.from(sheet)
        behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
        behavior.skipCollapsed = true
        // Keep the footer reachable on short screens and when the keyboard is visible.
        binding.scroll.post {
            if (isAdded && view != null) {
                val max = (resources.displayMetrics.heightPixels * .58f).toInt()
                if (binding.scroll.height > max)
                    binding.scroll.layoutParams = binding.scroll.layoutParams.apply { height = max }
            }
        }
    }

    override fun onDestroyView() {
        durationHours = null
        durationMinutes = null
        number = null
        time = null
        date = null
        input = null
        super.onDestroyView()
    }
}

class HabitCelebrationDialog : BaseDialogFragment<DialogHabitCelebrationBinding>() {
    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        DialogHabitCelebrationBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, state: Bundle?) {
        isCancel = true
        super.onViewCreated(view, state)
        val streak = requireArguments().getInt("streak", 1)
        binding.subtitle.isVisible = streak <= 1
        binding.title.text =
            if (streak <= 1) getString(R.string.hd_all_cleared)
            else
                getString(
                    R.string.ch_streak_title,
                    streak,
                )
        binding.message.text =
            if (streak <= 1) getString(R.string.hd_all_cleared_message)
            else
                getString(
                    R.string.ch_streak_message,
                    streak,
                )
        binding.icon.setImageResource(
            if (streak <= 1) R.drawable.ref_ic_img_finish_one
            else R.drawable.ref_ic_img_finish_streak
        )
        binding.keepGoing.setOnClickListener { dismiss() }
    }

    override fun measureWindow() {
        dialog?.window?.apply {
            setGravity(Gravity.BOTTOM)
            setLayout(
                (resources.displayMetrics.widthPixels - requireContext().dp(14)).coerceAtMost(
                    requireContext().dp(520)
                ),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            attributes = attributes.apply { y = requireContext().dp(14) }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setDimAmount(.6f)
    }
}

class HabitMedalDialog :
    BaseDialogFragment<com.example.base.databinding.DialogHabitMedalBinding>() {
    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        com.example.base.databinding.DialogHabitMedalBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, state: Bundle?) {
        isCancel = true
        super.onViewCreated(view, state)
        val category = requireArguments().getString("category")!!
        val target = requireArguments().getInt("target")
        val earned = requireArguments().getInt("count") >= target
        binding.icon.setImageResource(
            ReferenceAssets.drawable(
                "ref_ic_img_badge_${if (earned) "l" else "d"}_${category}_$target"
            )
        )
        binding.icon.alpha = if (earned) 1f else .45f
        binding.title.text =
            when (category) {
                "statistic" ->
                    if (target == 1) getString(R.string.ref_first_finish)
                    else
                        getString(
                            R.string.ref_finish_habit,
                            target,
                        )
                "perfect" ->
                    getString(
                        R.string.ref_perfect_days_count,
                        target,
                    )
                else -> getString(R.string.ref_streak_days, target)
            }
        binding.status.setText(if (earned) R.string.ref_badge_earned else R.string.ref_badge_locked)
        binding.close.setOnClickListener { dismiss() }
    }
}
