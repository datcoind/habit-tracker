# Today, Intro, tutorial and Journey parity audit

## Reference evidence

Audited the installed reference APK on physical phone `INYHHAU8IJSGNNSS`, starting from the user's cleared application data. Captures and UI trees are under `artwork/review/flow-audit/reference/`. The supplied decoded 1.4.0 XML and plainly readable UI event branches provide supplementary evidence. No encrypted catalogue or string protection was decoded.

The audit covers the requested paths, not a claim that every screen in the entire reference app is identical.

## Today

- The body of a regular/negative Habit opens its own statistics screen. A one-time task opens its editor, matching the readable Today click handler.
- Habit details have toolbar actions, separate schedule tags, horizontally scrollable per-habit summary cards and a month calendar. The subsequent review removed the extra chart/notes sections and made calendar dates return to Today. See [Today and editor refinement](TODAY_EDIT_REFINEMENT.md) for the latest behavior and verification.
- For a goal, the check control expands an inline record panel. Repetitions can be added or the remaining goal finished; duration also offers the timer. Future dates cannot be recorded. More collapses an expanded panel before showing a menu.
- More is anchored to the selected item. Pending regular habits offer Take a day off and Edit. Partial progress adds Undo. Finished/skipped habits expose note/edit and applicable undo; completed goals also offer More tracking. Future More follows the item detail route.
- Undo for goal progress subtracts the last recorded increment. `lastProgress` is an optional JSON field; legacy records without it fall back to clearing the existing progress. Saving edits preserves this metadata.

## Intro and tutorial

- The first setup screen starts with wake time, followed by end-of-day time, the six-card target grid and first Habit selection/custom text.
- Built-in choices proceed to local plan generation and the result. A custom Habit can configure a time goal first. Result copy includes routine, reminders, Journey and streak.
- The existing Fragment Navigation and startup/ad placement contracts remain intact; no new Activity flow is introduced. Restore opens the existing backup screen.
- A spotlight tutorial highlights the Habit, its check control and More, and explains Undo. Tapping the hint advances; Skip dismisses. Its step persists in a separate `habit_tutorial_v1` preference file. Existing completed installs do not suddenly show a tutorial; completing a fresh setup starts it. An empty schedule waits until a habit exists.
- Guide selections, generated result and tutorial progress survive recreation. The completion/Undo demonstration is presentation-only and does not write a completed Habit or alter existing records.

## Journey

- A new Journey opens its own introduction before joining. Introductions contain the actual four Key results and More to expect captured from each of all 12 reference Journeys (48 results, 47 expectations), plus the common 1–7 / 8–21 / 22–30 day phases.
- `reference_journey_introductions.json` is generated from ordinary visible UI text saved in `journey-intros.json`. Newly captured introduction-specific text uses English fallback.
- Joined Journeys open a vertical day/task list. Details returns to the introduction; restart/quit are in More and require confirmation. Future days have disabled check-in controls.
- The reference currently sends Start my journey to a Premium offer. No subscription was purchased. The app retains its existing local Journey joining, without inventing a billing integration. Joined layout structure was compared with the bundled XML; the full subscribed daily coaching flow could not be exercised on the reference. Existing local task definitions are preserved. Key-result pictograms use corresponding existing habit icons; their exact original resource ids were not available from the visible UI.

## Main changed files

- Domain/data: `TodayHabitActions.kt`, `HabitTutorialRepository.kt`, `LocalHabitTutorialRepository.kt`, `HabitRepository.kt`, `HabitJson.kt`, `LocalHabitRepository.kt`, `JourneyRepository.kt`, `LocalJourneyRepository.kt`.
- Presentation: `HabitHomeFragment.kt`, `HabitDetailFragment.kt`, `HabitGuideFragments.kt`, `HabitTutorialOverlay.kt`, `HabitTutorialViewModel.kt`, `JourneyIntroFragment.kt`, `JourneyDetailFragment.kt`, `HabitJourneyFragment.kt`, `HabitViewModel.kt`, `HabitEditFragment.kt`, `HabitModule.kt`.
- XML: dedicated Habit detail and Journey introduction, revised guide and joined Journey, inline Today goal controls, tutorial/phase strings and navigation destination.
- Tests: `TodayHabitActionsTest.kt`, `HabitFlowParityUiTest.kt`, `HabitTutorialPersistenceTest.kt`, last-progress persistence regression.

## Verification

Final verification on 25 December 2026:

- `bash gradlew -I /tmp/habit-ui-test.init.gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` — successful. The init script only isolates the instrumentation package; it is not needed to build the normal app.
- 76 local unit tests, zero failures/errors.
- 25 physical-device checks passed: 15 data/catalog/persistence checks; Intro + tutorial with recreation; Today body/More/inline recording; Journey introduction; joining/30-day list/details/quit; two travel-zone UI cases; duplicate badge; Missed status; week/category navigation; general navigation.
- [Device logs](../artwork/review/flow-audit/checks/) contain each successful result. Screenshots are under `artwork/review/flow-audit/reference/` and `artwork/review/flow-audit/app/`.
- Lint has zero errors. Existing and additional non-blocking warnings are retained in the generated lint report; the final count is 400 warnings.

 UI checks use uniquely identified temporary habits and restore the profile/tutorial state; they do not clear the user's app data. Physical UI methods are run sequentially because Xiaomi blocks initial instrumentation background launches. A temporary Gradle init script gives the instrumentation APK its own package id; the repository's existing Gradle configuration is preserved.

Official Android API references used: [NumberPicker text sizing and API 29 guards](https://developer.android.com/reference/android/widget/NumberPicker), [View menus](https://developer.android.com/develop/ui/views/components/menus), [lifecycle-aware coroutines](https://developer.android.com/topic/libraries/architecture/coroutines).

Debug handoff: `app/build/outputs/apk/debug/habit-tracker_v1.0.0-debug.apk`. No commit or push was performed.

## Review screenshots

- [Intro result, including streak](../artwork/review/flow-audit/app/final/intro-result.png)
- [First tutorial step](../artwork/review/flow-audit/app/final/tutorial-habit.png), [Undo step](../artwork/review/flow-audit/app/final/tutorial-undo.png)
- [Today inline progress](../artwork/review/flow-audit/app/final/today-inline-record.png), [More while pending](../artwork/review/flow-audit/app/final/today-more-pending.png)
- [Habit statistics](../artwork/review/flow-audit/app/final/habit-statistics.png)
- [Journey introduction](../artwork/review/flow-audit/app/final/journey-introduction.png), [joined day list](../artwork/review/flow-audit/app/final/journey-joined-days.png)
