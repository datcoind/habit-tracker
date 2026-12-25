# Today and Habit editor refinement

This audit follows the eight review points for Today, Habit details, edit/icon selection and popup menus. Reference captures and UI trees are in `artwork/review/refinement/reference/`. Existing vector assets were rendered on Android into `icon-contact.png` to identify the smile default accurately. Reference UI and plainly readable layouts/static grouping code were used; protected catalogue/string assets were not decoded.

## Behavior and appearance

- Today, Journey tasks and repeat selection use explicit AppCompat circular check/radio controls with fixed 24dp on/off drawables and no Material tint. Checking a habit changes the small circle; it does not fill its touch target. Finished cards have muted text/icon and a small tick beside Finished.
- Today item spacing follows the reference 60dp check column, 90dp card, 30dp glyph, 20dp leading padding, 16dp icon/title and trailing text gaps, 6dp status gap and 16dp inter-item spacing, using the existing calibrated reference dimensions. The check drawable is centered inside its full touch column; long status text stays on one line. Weekly/monthly/yearly progress is separated above the card. Future cards retain the reference start inset when the tick column is hidden. The 90dp baseline can grow for larger accessibility text.
- Today filters are ordered All, Morning, Afternoon, Evening, followed by Long term when relevant. Daypart icons and selected/unselected colors are explicit.
- Browsing weeks changes the visible week only. The selected day, list, date heading and recording target remain unchanged until a day is tapped. The bottom-right Today action returns both the selected day and visible week to the current local day. Browsed week/selected day survive recreation; following Today still refreshes after a date/time-zone change.
- Habit details have separate daypart/repeat tags, three horizontally scrollable per-habit summary cards and a vertically scrollable month calendar. The extra Statistics chart and Take a note list have been removed from this screen. Recording notes from the applicable Today More menu is retained.
- Tapping a date in the detail calendar sends that date back to Today, selects All and reveals its week, without recording a completion. Fragment results are delivered against the Home view lifecycle.
- Habit detail More contains Pause & Archive and Delete. Delete requires confirmation, removes only the selected id, persists across reload and refreshes reminder scheduling. Other habits, history and profile are preserved. Edit offers the same actions for saved habits.
- Edit uses a tinted glyph on a grouped icon/color card, separate repeat/goal cards, a two-column daypart grid, muted section headings and Advanced Settings. Custom new habits use smile icon 39; stored icons and preset-specific choices retain their original ids.
- Choose an icon is a bottom sheet with nine scrollable tabs, four columns and all 205 icons. Category membership and order follow the readable reference initialization; duplicate entries within a group are collapsed. The sixth category is Negative. Icon glyphs fit within a 50dp selection tile. Color selection uses its own grid. Both pickers stage changes: Cancel discards them; Save applies them. Pending selection survives recreation.
- Shared anchored popups provide an arrow, consistent padding/type, divider treatment, background dim and red destructive actions. Menus measure their labels before opening, fit the available width and can appear above low anchors. Positioning uses the visible bounds of the anchor, including rotated toolbar buttons, to avoid clipping the menu at the screen edge.

## Changed files

Presentation:

- `HabitHomeFragment.kt`, `HabitDetailFragment.kt`, `HabitEditFragment.kt`, `HabitEditorViewModel.kt`, `HabitViewModel.kt`, `HabitAppearanceDialog.kt`, `JourneyDetailFragment.kt`.
- New `HabitActionPopup.kt` and `HabitIconGroups.kt`.

Persistence:

- `domain/habit/HabitRepository.kt`, `data/habit/LocalHabitRepository.kt`: targeted deletion API.

Resources:

- Home, detail, edit, appearance sheet/item, Today item, repeat and Journey task XML layouts.
- Fixed circular tick selector/vectors, tag, editor selection tiles, icon tile, close/chevron/arrow/check vectors and localized `refinement_strings.xml` files.
- Today card radius, `today_spacing.xml`, and `ri_more_vertical.xml` (vertical dots without rotating the toolbar hit target).

Tests:

- New `HabitRefinementUiTest.kt`: week browsing, fixed tick geometry, date return, icon/color staging/recreation and confirmed deletion.
- `HabitCatalogFlowTest.kt`: validates all icon groups and renders the existing vector catalogue.
- `LocalHabitRepositoryTest.kt`: deletion reload, scheduling and preservation of unrelated history/profile.

## Verification

Device tests use temporary test-owned habits and isolated persistence files. No application data is cleared. The existing Gradle instrumentation package conflicts with the app package, so a temporary init script sets only the test package to `com.example.base.habitfeaturetest`; production Gradle configuration is unchanged.

Verified on 25 December 2026:

- `bash gradlew -I /tmp/habit-ui-test.init.gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` completed successfully after the Today spacing changes. There were 76 unit tests, zero failures/errors. See `artwork/review/refinement/checks/today-spacing-build.log`.
- Four isolated repository/catalog checks passed, covering deletion/reload/scheduling and all icon resources/groups (`final-persistence.log`).
- Physical UI checks passed for final spacing/circular checks/week selection/detail date return (`final-spacing-calendar.log`), icon and color staging/recreation (`final-icons.log`), More/delete cancellation/confirmation (`final-delete.log`), and Missed/today/future status (`final-missed.log`).
- Existing Today More/inline recording and week/catalog navigation/recreation regressions also passed (`final-today-flow.log`, `final-week-catalog.log`). This gives 10 distinct successful device checks: four data/catalog checks and six UI checks.
- A further background/travel-zone UI rerun stalled in the phone's ActivityScenario background transition and was stopped; it is not counted as a passing check. The phone's system date and time-zone settings were not changed. The previously documented travel checks and the date/streak unit tests are separate evidence.
- Logs and final review captures are under `artwork/review/refinement/checks/` and `artwork/review/refinement/app/final/`. Source captures remain under `reference/`.

The visual-only All-label alignment build in `handoff-build.log` also completed successfully; the last uppercase-width correction is compiled in `label-alignment-build.log` and reviewed on the phone. Final lint result: zero errors, 403 warnings (existing and non-blocking UI/style warnings remain). No commit or push was performed by this agent.

API positioning was checked against the [Android PopupWindow reference](https://developer.android.com/reference/android/widget/PopupWindow#setIsLaidOutInScreen(boolean)); absolute-screen positioning is guarded at API 29, with a window-relative fallback below it. The physical UI run covers the connected phone, not a device/OS matrix.

## Review artifacts

- [Final Today spacing](../artwork/review/refinement/manual/today-spacing-final.png)
- [Today spacing and circular ticks](../artwork/review/refinement/app/final/today-circle-finished.png)
- [Habit detail tags and scrollable cards](../artwork/review/refinement/app/final/detail-tags-stats.png)
- [More menu](../artwork/review/refinement/app/final/detail-more.png)
- [Edit Habit](../artwork/review/refinement/app/final/edit-default.png)
- [Choose an icon](../artwork/review/refinement/app/final/choose-icon-selected.png)
- Debug APK: `app/build/outputs/apk/debug/habit-tracker_v1.0.0-debug.apk`.
