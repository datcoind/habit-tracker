# Intro targets, fixed Habit input and Undo preview

## Reference behavior

The supplied reference XML, its plainly readable UI handlers and previously captured physical-device Intro screens were used for comparison. No protected strings or catalogue encryption was decoded, and no reference app data was cleared.

- The target screen permits multiple selections, preserves their selection order and prevents removing the final selection. Its first selected target determines the eight first-Habit suggestions.
- `layout_guide_4.xml` places the title and custom-Habit composer outside its list's ScrollView. Only the suggestions list scrolls between them.
- Plain guide metadata provides six ordered groups of eight preset ids and the flags for the optional time-goal page. Custom text and presets without that flag proceed directly to generation; applicable presets open the time-goal picker.
- The reference generation page uses a 0–100 `ValueAnimator` lasting 2,000 ms, with a 500 ms initial delay. It is an onboarding animation, not an AI service or a calculation of future streaks.

## Implemented behavior

- `HabitProfile.targets` stores ordered, distinct target ids. The legacy `target` remains the primary target, and profiles without the optional new field retain their previous single target. The optional preset id distinguishes a preset from custom text with the same name.
- Target selections, typed text, preset selection and generation/result state survive screen recreation. At least one target stays selected.
- The first-Habit list uses ListAdapter/DiffUtil and its own bounded RecyclerView. The title, “Or type your own”, input and action buttons stay outside that scrolling list. The Activity's existing IME inset handling remains the only system keyboard padding owner.
- Intro suggestions follow the reference's primary-target groups. The app's existing Journey recommendations continue to use that primary target; no unverified multi-target scoring algorithm was introduced.
- Completing setup creates the chosen Habit with actual preset icon, type, repeat/daypart and goal, or a custom daily Habit with the smile icon. An optional time goal overrides the duration; choosing no time goal disables it. Existing check-ins, notes and achievements are never copied from a template or invented by the animation.
- Wake/end-of-day choices remain real profile values used by the app's time-period settings. The first Habit and its goal/repeat affect Today and history. The animation itself creates no completions, streaks, scheduled notifications or Journey memberships.
- The Undo tutorial preview uses the same menu panel factory as real More popups: consistent card color/radius, typography, padding, row height and bounded 20dp icons. Preview placement is constrained to the screen and tutorial controls. Tapping tutorial Undo ends the guide without changing real Habit history.
- Shared Intro spacing is centralized in `intro_refinement_tokens.xml`; target cards, suggestion rows, title/footer and composer use consistent gaps. Existing Today spacing work is preserved.

## Files

- Domain: `HabitSetup.kt`, `HabitRepository.kt`.
- Data: `LocalHabitRepository.kt` (optional profile fields, legacy fallback).
- Presentation: `HabitGuideFragments.kt`, `HabitGuideCatalog.kt`, `HabitGuideHabitAdapter.kt`, `HabitViewModel.kt`, `HabitTutorialOverlay.kt`, `HabitActionPopup.kt`, `HabitModule.kt`.
- Resources: `fragment_habit_guide.xml`, `item_guide_target.xml`, `item_guide_habit.xml`, `ig_card.xml`, `ig_custom.xml`, `ig_selected.xml`, Intro tokens/percentage-format string.
- Tests: `HabitSetupTest.kt`, `HabitIntroPersistenceTest.kt`, `HabitIntroUiTest.kt`; existing full Intro/tutorial regression updated for the reference custom-Habit route.

## Verification

Verified on the connected physical Android phone, 25 December 2026:

- `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` completed successfully using the existing temporary instrumentation-package override. All 81 unit tests passed. Lint reports 0 errors and 402 warnings across the project; this is not a warning-free lint claim.
- Two isolated persistence tests passed: ordered multiple targets/preset identity survive reload, and legacy profiles retain their single-target behavior.
- Five physical-device UI scenarios passed: multiple selection plus fixed composer/list scrolling (including all six groups having eight suggestions); preset selection survives recreation and follows the correct optional goal route; Undo uses bounded menu icons without changing history; complete Intro creates the custom Habit with smile icon, goal OFF and empty check-ins then runs/restores/dismisses tutorial; real More/delete still requires confirmation and deletes only its fixture.
- Target order, input text and preset selection were checked after Activity recreation. Actual screenshots were reviewed for multi-selection, first-Habit layout, result and Undo menu.
- An initial instrumentation launch stalled on the device; it was stopped and the scenarios were rerun successfully. No reference-app data was cleared. Fixtures created by the successful tests were removed by id.
- `git diff --check` passed. The phone's original `stay_on_while_plugged_in=0` setting was restored and read back as `0`.

Review captures: [multiple targets](../artwork/review/intro-refinement/app/intro-refinement/targets-multi.png), [fixed composer](../artwork/review/intro-refinement/app/intro-refinement/first-habit-fixed.png), [list after scrolling](../artwork/review/intro-refinement/app/intro-refinement/first-habit-list-scrolled.png), [Undo menu](../artwork/review/intro-refinement/app/intro-refinement/undo-menu.png), [result](../artwork/review/intro-refinement/app/intro-refinement/result.png).

Build and device-run logs are available locally under `artwork/review/intro-refinement/checks/` (ignored log artifacts). Debug APK: `app/build/outputs/apk/debug/habit-tracker_v1.0.0-debug.apk`.
