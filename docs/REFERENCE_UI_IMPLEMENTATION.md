> Latest Create/Today/history updates: see [catalogue and Today parity](CATALOG_TODAY_PARITY.md). Older scope/verification below describes its original implementation slice.

# Reference UI reconstruction: Journey, History and Me

## Reference and tools

The user-provided XAPK is Habit Tracker 1.4.0 (27). The physical Xiaomi device has reference version 1.3.9. The device UI is the visual baseline; decoded 1.4.0 resources and code supply images, icons, fonts and catalogue data. Minor differences between those versions remain possible.

Used MCP ApkTool `get_resource_file` for layout XML and the existing decoded workspace. Used Jadx CLI output for `i03`, `ez2`, `d03`, `o03`, `JourneyAdapter`, and a fresh `--show-bad-code --single-class rb` pass. The latter generated readable partial output with four decompilation errors; it is not treated as fully recovered source. No string decryption, APK patching, billing bypass, original account access or private API calls were performed.

The original catalogue is local: `i03` constructs 12 Journey definitions from drawable/string resources and 68 task definitions. `JourneyAdapter` loads drawable resource IDs. The inspected `rb.h` path reads local JourneyData/JourneyRecord data and adds Recent, Recommended for you and All journeys sections. This path does not require a remote catalogue API. This does not establish that every feature of the original app is offline; its account sync and ad SDKs are separate concerns.

## Implemented

- Actual APK cover images, habit icons, bottom navigation icons, Me icons, achievement vectors and four fonts, under the `ref_` prefix. Audio files were not copied.
- Scalable dimension buckets from the APK, including the sw400dp bucket used by the phone. Header typography, diagonal Journey card overlays, recommendation carousel, card radii and bottom navigation follow the inspected resources and device captures.
- Journey: Recent, Recommended for you, all 12 catalogue entries, detail cover/description, all task descriptions/icons, 30-day preview, free joining, persisted task check-in, restart and quit confirmation. No premium or rewarded-ad prerequisite.
- Recommendations are deterministic and local, using the onboarding target. The inspected original recommendation method is partially decompiled; the new implementation does not claim identical ranking for every profile. The All journeys ordering uses the visible original ordering, with recommendations moved to the end of that list.
- Journey progress uses an explicit daily task checklist. The original stage-specific day-by-day task scheduling has not been ported exactly; the imported task content is complete, but it is not a promise of identical coaching logic.
- History: Calendar, All Habits and Achievements are separate child Fragments, hosted by ViewPager2/TabLayout. Calendar shows real current/best streak, completion counts/rate, navigable months, selected-day records and habit detail. All Habits has Active/Archived sections; archiving preserves records. Achievements show three groups of actual APK badges with thresholds derived from real records.
- Me: grouped Backup & Restore, Notification, General settings, Language Options, Share, Rate and Feedback rows. Removed the Premium promotion. General settings has Time periods, first weekday, privacy disclosure and delete confirmation. Time settings are persisted and first weekday updates Home/History.
- Notification: four reference-style cards, enabled state, time picker and repeat weekdays. Requests notification permission only after enabling a reminder. Uses inexact AlarmManager delivery, reschedules after boot/timezone changes and does not request exact-alarm access. Delivery time can be delayed by Android battery management. Reminder delivery was not waited for during this UI task.
- Backup: user-selected SAF JSON file, bounded input, schema/date/range validation, round-trip of habits/profile/Journey/settings, and confirmation before replacement. This is app-owned local/file backup, not the original app's Google sync. No original backend credentials are reused.
- Language Options exposes the 11 source languages. Catalogue content and exact matching labels use the APK translations; new labels explicitly retain English fallback. This is partial interface localization, not a claim that every new sentence has been translated.
- Share opens the Android chooser. Rate explicitly states that this development app has not been published. Feedback saves locally and explains that no support email is configured; it does not silently send messages.

## Structure

- Domain: `JourneyRepository.kt`, `HabitSettingsRepository.kt`, `HistorySummary.kt`, extended `HabitRepository.kt`.
- Data: `LocalJourneyRepository.kt`, `LocalHabitSettingsRepository.kt`, `ReminderScheduler.kt`, extended local habit persistence.
- UI: dedicated Journey/detail, History/calendar/habits/achievements, Me/general/time/notification/language/backup/privacy/feedback/habit-detail Fragments. Shared row adapter uses ListAdapter/DiffUtil; state is exposed by Koin ViewModels and collected with lifecycle helpers.
- Resources: `reference_journeys*.json`, `ref_` assets/tokens/dimensions, reference layouts and translations; habit navigation graph and bottom bar.
- Existing habit storage keys are preserved. Archive metadata is optional for backward compatibility. Additional settings and Journey progress use separate versioned stores.
- Test APK ID is `com.example.base.habitfeaturetest` to avoid replacing an older unrelated `.test` package on the phone. Data tests use isolated preferences; scheduler effects are disabled in those tests.

## Device work and limits

Reference and reconstructed screenshots are under `artwork/review/reference-ui/`. No microphone/system audio was recorded. After the user requested physical-device-only work, the emulator was stopped; all later verification uses the connected physical phone.

This is a reconstruction of the inspected screens, not a certified pixel-perfect clone of every screen/state in both source versions. Google account sync, published-store rating, support-email delivery and an identical original coaching schedule require separate product configuration/work.

## Verification

- `:app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:lintDebug`: successful after resource fixes. 40 unit tests, zero failures; lint report has zero errors (warnings remain).
- Final typography/card wrapping pass: `:app:assembleDebug :app:lintDebug`, BUILD SUCCESSFUL in 36 seconds.
- Physical phone: `ReferenceJourneyDataTest` (2) and `LocalHabitRepositoryTest` (2) passed. Isolated data covers catalogue completeness, join idempotency, progress reload/restart/quit, future-day rejection, archive/backup round trip and invalid-backup rejection.
- A first Espresso navigation attempt failed: the phone blocked a background Activity launch, and the navigation item view was taller than its new parent bar. The bar was corrected to the Material Components widget style; subsequent physical UI XML shows every bottom item at `[*,2496][*,2664]`, matching the reference height without clipping.
- Direct physical-phone audit completed all 11 screens without modifying records or reminder switches: Journey/detail, Calendar, All Habits, Achievements, Me, General settings, Time periods, Notification, Backup and Languages. Final screenshots/XML are in the review directory.
- 120 imported image/vector/font files were checked byte-for-byte against the decoded resources.
- No commit, push, release upload or production account action was performed.
- Final Espresso rerun on the physical phone, after correcting the bar and bringing the app to the foreground: `ReferenceNavigationSmokeTest`, OK (1 test), 6.103 seconds. Journey/detail, History tabs, Me → General → Time periods, Backup and Activity recreation passed. Total for this task: 40 unit tests and 5 passing physical-device instrumentation tests.
