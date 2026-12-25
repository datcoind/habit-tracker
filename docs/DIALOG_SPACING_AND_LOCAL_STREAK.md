# Dialog, spacing and local-calendar streak audit

## Reference evidence and scope

Compared with the installed reference app on the physical phone and the supplied readable UI layouts. Captures are under `artwork/review/dialog-audit/reference/`. Important states include All cleared, the achievement card, Habit More (Reset / Pause & Archive / Delete), and Reset/archive/delete confirmations. No reference Habit was reset, archived or deleted during the audit.

The reference's `layout_common_alert_dialog.xml`, `layout_take_off_dialog.xml`, picker layouts and `dialog_important_remind.xml` establish the component families. The reference Reset handler removes tracking/configuration history, reuses the Habit configuration and moves its start date to the current local date. Only supplied image/vector resources were imported for the celebration; no reference audio is used.

## Dialog inventory

| Family | Updated app flows |
| --- | --- |
| Confirmation | Habit Reset, archive/activate, delete, discard draft, duplicate/edit existing, take day off, reset/delete app data, backup restore, Journey restart/quit, rating information |
| Bottom-sheet pickers | Daily goal type, repeat count, duration hours/minutes, end mode/date/day count, reminder time, Today date, first weekday, time periods, reminder weekdays |
| Input and tracking | Feedback input/validation, Habit note/mood, repetition and timer recording |
| Artwork | All cleared / multi-day streak celebration and achievement preview |
| Anchored menus | Shared Today / detail / Edit / Journey menu component; Habit detail and Edit include Reset first |

App-owned dialogs share resource-based typography, surface colors, corners, action sizing and content gaps. Confirmations use a centered card; pickers stage their values and require Save, with Cancel leaving data alone. Dialog arguments and view state survive Activity recreation. Results are handled by the recreated host Fragment instead of retaining an obsolete screen callback. Backup content awaiting confirmation is retained in the settings ViewModel and cleared on cancellation; process death requires choosing the backup again.

All cleared uses the reference bottom celebration pattern with the supplied coin art, a patterned card, Congratulations, All cleared and Keep going. A longer streak uses its own supplied art and actual streak count. Opening this dialog itself does not write check-ins. The existing action-driven completion effect remains the trigger.

External Android permission/document/share UI and third-party ad/account/billing dialogs are owned by their respective services; app dialogs do not imitate those services or claim an account connection.

## Reset behavior

- Available for an existing Habit from detail and Edit: Reset, Pause & Archive, Delete.
- Requires confirmation. Cancel, Back or an outside tap does not reset the Habit.
- Resets only the selected id, starts it on the current local date and removes its completions, skipped dates, progress, last increment, notes and effective schedule history.
- Keeps its identity, name, icon, color, type, repeat, daypart, goal, encouragement and reminder. An expired end date is cleared so the restarted Habit can run again; a future end date is retained. Archive state is preserved.
- Persists atomically under the existing repository lock, refreshes reminder scheduling, updates statistics and refreshes the editor draft so saving it cannot restore old check-ins.
- Other Habits, profile and Journey data are unaffected. Resetting intentionally removes that Habit's contributions to derived history and streaks.

## Spacing review

Shared screen gutters, toolbar height, section gaps and touch targets are centralized in `habit_spacing.xml`. Existing Today card/calendar geometry and Intro fixed-composer work are retained. Settings rows reserve a gap before their trailing arrow; reminder actions have consistent touch height and no inherited button insets. Note/record panels use the dialog spacing and typography; single-column wheels are centered at their content width. Edit daypart labels stay on one line instead of breaking a word around an icon. Dialog content scrolls on short screens while picker actions stay outside the scroll area. The new dialog action padding uses start/end attributes supported by minSdk 24.

## Streak contract

- The device's current zone is resolved on every clock read. Active screens observe date/time/time-zone changes and refresh again when resumed. No permanent zone from first launch is cached.
- A record keeps its chosen local calendar date. Travel or clock adjustment does not relabel it, duplicate it or delete it.
- **Current streak** ends on the current local date, or yesterday while today is not settled. Tomorrow's saved record can exist after a westbound flight or manual clock rewind, but cannot extend today's current streak.
- **Best streak, total records and earned perfect days** are derived from saved history, including dates now ahead of the local clock. They do not disappear just because the clock was moved back by more than two days. Weekly totals and scheduled completion rate end at today's local date.
- A forward date jump exposes the uncompleted scheduled dates as Missed and can break the current streak. Returning the clock recomputes the view from the same records. No missed/completed record is fabricated by changing the clock.
- DST follows local midnight rather than a fixed 24-hour interval. Crossing the date line follows the same calendar rule: skipped required calendar dates are not silently forgiven; an unfinished today retains yesterday's streak.
- Future check-ins are rejected relative to the local date at write time. Completion celebrations also recheck that the local day did not change during the write.

This is an offline local-calendar policy. If the user deliberately sets an incorrect system date, that becomes the app's local date. The app cannot determine the true civil date independently or promise anti-cheating without an authoritative time service. No unrequested server/time dependency was added.

## Portrait orientation

The single app Activity now declares `screenOrientation="portrait"` in the manifest, so startup and every Fragment/dialog inherit the portrait request immediately. The existing BaseActivity portrait request is retained. This does not disable lifecycle restoration for locale, process or other configuration changes. Android/OS-managed external surfaces keep their own behavior. Android can override orientation requests on large screens; see the [official Activity orientation contract](https://developer.android.com/guide/topics/manifest/activity-element#screen).

## Changed files

- `AndroidManifest.xml`: app-owned navigation host requests portrait before startup.
- `ui/fragments/habit/HabitDialogs.kt`: shared alert/picker/celebration/medal components and host result contract.
- Home/detail/Edit/Create/History/Profile/Journey controllers, appearance sheet and settings ViewModel: route existing flows to those components.
- `domain/habit/HistorySummary.kt`, `HabitSetup.kt`, `HabitRepository.kt`, local repository and Habit ViewModel: current-vs-lifetime calendar rules, selected-Habit restart and completion-day guard.
- Dialog XML, shared spacing/styles/drawables, supplied celebration artwork, and targeted screen/list spacing.
- `HabitTimezoneStreakTest.kt`, `HabitSetupTest.kt`, `HabitResetPersistenceTest.kt`, `HabitDialogUiTest.kt`, `HabitTimezoneUiTest.kt`.

## Verification

Verified on 25 December 2026:

- `bash gradlew -I /tmp/habit-ui-test.init.gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` completed successfully for the dialog/streak code. All **86 unit tests passed**, with zero failures/errors.
- The portrait manifest update was also built with `:app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug`. The merged manifest contains the portrait request for the app's navigation Activity. Final lint reports **0 errors, 405 warnings** across the project, including the intentionally requested fixed orientation.
- **15 distinct physical-device checks passed**: five dialog UI scenarios (Reset from detail and Edit, staged pickers, celebration/date calendar, Settings cancellation, note/record/day-off); three travel UI scenarios; three time-zone/persistence scenarios; one isolated Reset/reload/reminder-scheduling scenario; and three regressions for confirmed deletion, screen navigation and Journey join/quit.
- Reset cancellation/recreation/confirmation, Save after Edit Reset, unchanged unrelated Habits, typed note restoration, and cancellation of reset/delete-all were asserted. Test-owned fixtures were removed by id/prefix; the user's app data was not cleared.
- The time-zone UI checks change only the test process's default zone and restore it. The phone's system date, zone, rotation preferences and volume were not changed. Clock-forward/rewind, future-date exclusion, lifetime-history retention and DST are covered by deterministic unit tests.
- Some initial device runs hit MIUI background-launch or Espresso keyboard timing. The test harness now opens the app before ActivityScenario launch and dismisses the IME through the platform API. Those affected scenarios were rerun successfully; stalled attempts are not counted as passing checks.
- Earlier lint attempts found API-26-only style padding and a restricted AppCompat tint setter. Both were replaced with supported APIs before the successful verification.
- XML parsing and `git diff --check` passed. Existing unrelated changes, including `values/strings.xml`, were preserved. No commit or push was made.

Successful run logs are available locally under `artwork/review/dialog-audit/checks/` (ignored `.log` artifacts). The build logs are retained in `/tmp/dialog-audit-verified.log`, `/tmp/dialog-portrait-final-build.log` and `/tmp/dialog-handoff-build.log`.

Review images: [All cleared](../artwork/review/dialog-audit/app/dialog-audit/all-cleared.png), [Habit More including Reset](../artwork/review/dialog-audit/app/dialog-audit/detail-menu-reset.png), [Reset confirmation](../artwork/review/dialog-audit/app/dialog-audit/reset-confirmation.png), [Reset from Edit](../artwork/review/dialog-audit/app/dialog-audit/edit-reset-confirmation.png), [goal type](../artwork/review/dialog-audit/app/dialog-audit/goal-type-picker.png), [duration](../artwork/review/dialog-audit/app/dialog-audit/duration-picker.png), [time picker](../artwork/review/dialog-audit/app/dialog-audit/time-picker.png), [note](../artwork/review/dialog-audit/app/dialog-audit/note-dialog.png).

APK: `app/build/outputs/apk/debug/habit-tracker_v1.0.0-debug.apk`.

The connected phone is the physical UI verification target; this does not claim a tablet/OS/font-scale matrix. The phone's temporarily enabled USB stay-awake setting was restored and verified against its saved original value (`0`). The final APK was installed successfully and the app was reopened for review.
