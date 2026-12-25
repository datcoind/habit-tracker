> Latest Create/Today/history updates: see [catalogue and Today parity](CATALOG_TODAY_PARITY.md). Older scope/verification below describes its original implementation slice.

> Updated implementation: see [Reference UI reconstruction](REFERENCE_UI_IMPLEMENTATION.md). Journey, History and Me below describe the earlier first slice; the new implementation replaces those simplified screens.

# Intro → Home implementation

## Scope

The launcher now uses `habit_nav_graph.xml`, bypassing the existing Splash, Language, Onboarding and ad host screens. Existing legacy files remain available but are not part of the new graph. No Billing, paywall or rewarded-ad prerequisite exists in this implementation. There is no habit quota.

Separate fragments: Intro, WakeTime, SleepTime, PersonalTarget, FirstHabit, HabitGoal, PlanReady, HabitHome, HabitJourney, HabitHistory and HabitProfile. Guide fragments share a base layout/controller; each destination is independently restored by Fragment Navigation.

Reference: decoded 1.4.0 layouts `activity_new_user_guide`, `layout_guide_1`–`5`, `activity_guide_result`, `fragment_today_new`, and their color/text resources. The APK, rather than Figma, is the user-requested visual reference. Dark tokens #21242B / #121316 and purple habit cards follow these resources. The introductory illustration is newly drawn vector artwork; protected images/audio were not copied. This is a reconstruction from static resources, not a verified pixel-identical rendering of the original runtime app.

## Working interactions

- Wake/sleep spinner pickers, personal target choice, first habit from presets/custom text, optional time goal and skip/back.
- Atomic first-habit creation and setup completion. Returning users go directly to Home; navigation back from Home cannot return to the guide.
- Home week/date selection, Morning/All filters, add unlimited daily habits, check-in/undo for existing dates; future check-in is rejected. First habits are currently Morning habits; Afternoon/Evening have honest empty states.
- History lists persisted completion dates. Me edits start/end of day. Journey offers starter habit shortcuts; the full multi-day journey engine is outside this Intro–Home slice.
- Repository-backed local persistence, immutable Flow state, lifecycle-aware collection, Koin and ListAdapter. Preferences use new `habit_local_v1` storage; legacy keys are untouched.

The current time goal is metadata; a running timer, scheduled reminders, full habit editing/repeat modes, rich statistics, notes, multi-day journey engine and account sync are future feature work. No fake account restore is offered. The generation-progress interstitial is omitted because no remote plan generation is performed.

## Files

- `app/src/main/java/com/example/base/ui/fragments/habit/`: fragments, ViewModel, adapter.
- `app/src/main/java/com/example/base/domain/habit/`: models and repository interface.
- `app/src/main/java/com/example/base/data/habit/`: local repository.
- `app/src/main/java/com/example/base/di/HabitModule.kt`: feature wiring.
- `MainActivity.kt`, `MyApplication.kt`, manifest and activity layout: entry point and startup integration.
- Resources prefixed `habit_`, three feature layouts and the habit navigation graph.
- `app/src/androidTest/java/com/example/base/habit/LocalHabitRepositoryTest.kt`: idempotency, reload, undo, no quota and future-date checks. Tests use isolated storage names.

Legacy ads dependencies/module are retained to avoid breaking legacy sources, but the new feature never invokes ad loading or purchase APIs. MyApplication no longer initializes ad configuration/attribution for startup.

## Verification

- `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug`: BUILD SUCCESSFUL; 35 unit tests, zero test failures. Lint completed with zero errors and 151 warnings/informational findings across the repository (including legacy code and dependency notices).
- `:app:assembleDebugAndroidTest`: BUILD SUCCESSFUL.
- Emulator Pixel_10 / API 37: LocalHabitRepositoryTest passed both tests.
- Installed and launched the debug APK; inspected Intro screenshot. UI navigation test is recorded separately below.
- Parsed 21 feature XML resources; inspected git status. No commit created.
- `HabitSetupNavigationTest`: OK (1 test), 14.677 seconds. Traversed Intro → wake → sleep → target → first habit → goal → result → Home, verified created habit and Activity recreation. The first attempt timed out in Espresso's close-keyboard action; removing that unnecessary test action resolved it.
