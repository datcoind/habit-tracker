package com.example.base.ui.fragments.habit.settings

import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import com.example.base.R
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment

class HabitBackupFragment : ReferenceSettingsFragment(R.string.ref_backup) {
    private val saveDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri
            ->
            if (uri != null) settings.saveBackup(uri.toString()) { message(R.string.ref_saved) }
        }
    private val openDocument =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                settings.readBackup(uri.toString()) { json ->
                    if (isBindingActive)
                        run {
                            settings.pendingRestore = json
                            HabitDialogs.confirm(
                                this,
                                "restoreBackup",
                                R.string.ref_backup_import,
                                R.string.ref_restore_confirm,
                                R.string.ref_backup_import,
                            )
                        }
                }
        }

    override fun renderRows() {
        submit(
            listOf(
                ReferenceRow.Heading("", "top"),
                ReferenceRow.Setting("note", getString(R.string.ref_backup_note), arrow = false),
                ReferenceRow.Heading("", "actions"),
                ReferenceRow.Setting("export", getString(R.string.ref_backup_export), group = 1),
                ReferenceRow.Setting("import", getString(R.string.ref_backup_import), group = 3),
            )
        )
    }

    override fun onRow(key: String) {
        when (key) {
            "export" -> saveDocument.launch("habit-tracker-backup.json")
            "import" -> openDocument.launch(arrayOf("application/json", "text/plain"))
        }
    }

    override fun onHabitDialogCancelled(key: String) {
        if (key == "restoreBackup") settings.pendingRestore = null
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        if (key == "restoreBackup")
            settings.pendingRestore?.let { json ->
                settings.restoreBackup(json) {
                    settings.pendingRestore = null
                    message(R.string.ref_restored)
                }
            }
    }
}
