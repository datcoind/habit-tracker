# Local time, repeat and Today status

## Agreed calendar behavior

Follow the APK's repeat schedule and derive status from the selected local calendar date. Missing a check-in does not remove the habit from later scheduled dates. Do not write automatic missed records or shift saved check-in dates when the device zone changes.

Example: an everyday habit created on 23 December, viewed on 25 December, with no check-ins:

| Date | Today item |
|---|---|
| 23 December | Missed |
| 24 December | Missed |
| 25 December | No missed/finished/skipped label yet |
| 26 December | No status label; future check-in is unavailable |

A goal's numerical progress and flexible-period counter are separate from its status label. Days outside the configured repeat mask are not missed occurrences. Finished and Skipped records retain their explicit status.

For flexible week/month/year repeats, keep the period counter separate. A settled quota shows the reference's “Do it more if you wish!” message on an unused date; an unused past date with enough remaining dates in the period uses the reference's remaining-period treatment. Partial progress on an elapsed due date still shows Missed and its progress. Period calculations use the configured first weekday consistently in Today, statistics, the streak completion effect and reminder eligibility.

Reference: supplied APK 1.4.0, `TodayAdapter.d` (Missed prefix), the date/record and flexible-period branches in a partial `--show-bad-code` decompilation of `TodayAdapter.convert`, and original string resources. Jadx reported one decompilation error; the entire method is not claimed as fully recovered source. Matching source status labels were imported from available XML locales. Two new month/year remaining-period labels use English fallback.

## Timezone policy

- Read both the current instant and the current device zone through one injectable `HabitTimeSource`. The production implementation resolves `ZoneId.systemDefault()` on each read, rather than capturing a fixed default-zone clock at startup.
- While a screen is active, listen to system minute/date/time/timezone broadcasts. Collection re-registers and emits the current day after backgrounding. `onResume` also refreshes synchronously. No background polling, additional permission or server dependency is introduced.
- Today follows the new local day across midnight or zone changes. If the user explicitly selected a historical/future date, keep that date selected. History and achievements refresh from the same source.
- Saved check-in keys remain local ISO dates. They are not converted to the destination zone. Check-in is idempotent per habit/date; repeating the same date after westbound travel does not grant another calendar day.
- Retain already saved completions up to two calendar dates ahead of the new local day when calculating earned historical totals/streaks. This covers the maximum 26-hour difference between world zones; arbitrary distant future dates do not extend the streak. New future check-ins remain rejected by the repository. This is compatibility for existing date-only records, not a trusted travel detector or anti-cheat mechanism.
- Under the selected strict calendar policy, an eastbound date-line jump does not auto-complete the skipped calendar date. A due date without a record remains Missed and can break the streak. No travel-grace or fabricated finished day is granted.
- DST boundaries use local calendar dates rather than elapsed 24-hour blocks. Timer elapsed time continues to use the existing monotonic `SystemClock.elapsedRealtime()` implementation.

The device's selected time and zone are authoritative. No location permission is used. Existing preference keys, record dates and backup formats are unchanged.

## Changed files

- `domain/habit/HabitTimeSource.kt`: injectable clock snapshot and dynamic system-zone resolution.
- `data/habit/AndroidHabitTimeSource.kt`: lifecycle-collected system time notifications.
- `domain/habit/HabitItemStatus.kt`: status precedence and flexible-period status rules.
- `domain/habit/HistorySummary.kt`, `TodaySchedule.kt`: retained earned dates and consistent week boundaries.
- `data/habit/LocalHabitRepository.kt`, `ReminderScheduler.kt`: shared date validation and week-quota eligibility.
- `ui/fragments/habit/HabitViewModel.kt`, `HabitEditorViewModel.kt`, `HabitHomeFragment.kt`, `HabitHistoryFragment.kt`: shared time, date refresh/pinning, daily status and period counters.
- `di/HabitModule.kt`, `res/layout/item_habit.xml`, status strings/locales and period-progress copy.
- New local-time/status/streak unit tests and timezone, persistence and status UI instrumentation tests.

## Verification

Before the fix, the physical-phone timezone test failed with expected “25 Dec” but actual “24 Dec” after returning from another process-local zone. The initial missed-status UI test failed because no Missed label existed. A unit regression also reproduced the week quota resetting on Monday even when Sunday was configured as the first weekday.

Final debug verification (25 December 2026):

- `bash gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` — BUILD SUCCESSFUL.
- 71 unit tests, zero failures/errors.
- Lint: zero errors, 342 warnings remain in the project.
- Physical-device instrumentation: all 19 tests passed — 13 data/catalog checks, both timezone UI cases, existing-habit UI, Missed status UI, category/week navigation and general navigation. Individual logs are under `artwork/review/timezone/`; `final-data.log` and the six individual UI logs contain the successful results.
- Xiaomi blocks initial instrumentation background launches. Bringing the test Activity forward through `adb shell am start` lets each UI case complete; UI methods are run separately.

See also [existing habits in Create](HABIT_DUPLICATE_PARITY.md).

 Instrumentation changes only the app test process's default zone and restores it; the phone's system time, zone and automatic-time settings are not changed. Persistence tests use isolated preference files. The status UI test temporarily adds a uniquely identified test habit and removes only that id afterward.

Official API references used: [Android system broadcasts](https://developer.android.com/reference/android/content/Intent), [ContextCompat receiver registration](https://developer.android.com/reference/androidx/core/content/ContextCompat), [Java time Clock](https://developer.android.com/reference/java/time/Clock), [Koin ViewModel DSL](https://insert-koin.io/docs/reference/koin-core/viewmodel/).
