# Today and Habit editor refinement

This audit follows the eight review points for Today, Habit details, edit/icon selection and popup menus. Reference captures and UI trees are in `artwork/review/refinement/reference/`. Existing vector assets were rendered on Android into `icon-contact.png` to identify the smile default accurately. Reference UI and plainly readable layouts/static grouping code were used; protected catalogue/string assets were not decoded.

## Behavior and appearance

- Today, Journey tasks and repeat selection use explicit AppCompat circular check/radio controls with fixed 24dp on/off drawables and no Material tint. Checking a habit changes the small circle; it does not fill its touch target. Finished cards have muted text/icon and a small tick beside Finished.
- Today filters are ordered All, Morning, Afternoon, Evening, followed by Long term when relevant. Daypart icons and selected/unselected colors are explicit.
- Browsing weeks changes the visible week only. The selected day, list, date heading and recording target remain unchanged until a day is tapped. The bottom-right Today action returns both the selected day and visible week to the current local day. Browsed week/selected day survive recreation; following Today still refreshes after a date/time-zone change.
- Habit details have separate daypart/repeat tags, three horizontally scrollable per-habit summary cards and a vertically scrollable month calendar. The extra Statistics chart and Take a note list have been removed from this screen. Recording notes from the applicable Today More menu is retained.
- Tapping a date in the detail calendar sends that date back to Today, selects All and reveals its week, without recording a completion. Fragment results are delivered against the Home view lifecycle.
- Habit detail More contains Pause & Archive and Delete. Delete requires confirmation, removes only the selected id, persists across reload and refreshes reminder scheduling. Other habits, history and profile are preserved. Edit offers the same actions for saved habits.
- Edit uses a tinted glyph on a grouped icon/color card, separate repeat/goal cards, a two-column daypart grid, muted section headings and Advanced Settings. Custom new habits use smile icon 39; stored icons and preset-specific choices retain their original ids.
- Choose an icon is a bottom sheet with nine scrollable tabs, four columns and all 205 icons. Category membership and order follow the readable reference initialization; duplicate entries within a group are collapsed. The sixth category is Negative. Icon glyphs fit within a 50dp selection tile. Color selection uses its own grid. Both pickers stage changes: Cancel discards them; Save applies them. Pending selection survives recreation.
- Shared anchored popups provide an arrow, consistent padding/type, divider treatment, background dim and red destructive actions. Menus fit the available width and can appear above low anchors.

## Changed files

Presentation:

- `HabitHomeFragment.kt`, `HabitDetailFragment.kt`, `HabitEditFragment.kt`, `HabitEditorViewModel.kt`, `HabitViewModel.kt`, `HabitAppearanceDialog.kt`, `JourneyDetailFragment.kt`.
- New `HabitActionPopup.kt` and `HabitIconGroups.kt`.

Persistence:

- `domain/habit/HabitRepository.kt`, `data/habit/LocalHabitRepository.kt`: targeted deletion API.

Resources:

- Home, detail, edit, appearance sheet/item, Today item, repeat and Journey task XML layouts.
- Fixed circular tick selector/vectors, tag, editor selection tiles, icon tile, close/chevron/arrow/check vectors and localized `refinement_strings.xml` files.
- Today card radius.

Tests:

- New `HabitRefinementUiTest.kt`: week browsing, fixed tick geometry, date return, icon/color staging/recreation and confirmed deletion.
- `HabitCatalogFlowTest.kt`: validates all icon groups and renders the existing vector catalogue.
- `LocalHabitRepositoryTest.kt`: deletion reload, scheduling and preservation of unrelated history/profile.

## Verification

Device tests use temporary test-owned habits and isolated persistence files. No application data is cleared. The existing Gradle instrumentation package conflicts with the app package, so a temporary init script sets only the test package to `com.example.base.habitfeaturetest`; production Gradle configuration is unchanged.

Final command and observed device results are recorded below after verification. Logs and screenshots are under `artwork/review/refinement/`.
