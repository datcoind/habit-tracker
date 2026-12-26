package com.example.base.ui.fragments.habit.settings

import com.example.base.R
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment

class HabitLanguageFragment : ReferenceSettingsFragment(R.string.ref_languages) {
    private val languages = listOf(
        "en" to "English",
        "de" to "Deutsch",
        "es" to "Español",
        "fr" to "Français",
        "pt" to "Português",
        "ru" to "Русский",
        "zh-CN" to "简体中文",
        "ar" to "العربية",
        "tr" to "Türkçe",
        "ja" to "日本語",
        "ko" to "한국어"
    )

    override fun renderRows() {
        submit(buildList {
            add(
                ReferenceRow.Heading(
                    "",
                    "top"
                )
            )
            languages.forEach { (code, name) ->
                add(
                    ReferenceRow.Setting(
                        "lang:$code",
                        name,
                        if (settings.settings.value.language == code) getString(R.string.habit_selected) else ""
                    )
                )
            }
            add(ReferenceRow.Heading("", "note"))
            add(
                ReferenceRow.Setting(
                    "note",
                    getString(R.string.ref_language_note),
                    arrow = false
                )
            )
        })
    }

    override fun onRow(key: String) {
        if (key.startsWith("lang:")) settings.save(
            settings.settings.value.copy(
                language = key.substringAfter(
                    ':'
                )
            )
        ) { if (isAdded) requireActivity().recreate() }
    }
}
