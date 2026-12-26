# Habit presentation packages

The Habit XML/ViewBinding UI lives under `app/src/main/java/com/example/base/ui/fragments/habit/`.

| Package | Responsibility |
| --- | --- |
| `splash` | Startup UI, consent/config gate and interstitial handoff |
| `today` | Today screen and habit rows |
| `create`, `catalog` | Create flow, preset categories and habit catalog |
| `editor` | Edit and repeat screens, editor ViewModel |
| `detail`, `record` | Habit detail, notes and record dialogs |
| `journey` | Journey list, introduction, detail and ViewModel |
| `history` | History, calendar, habits and achievements |
| `profile`, `settings` | Me, general, notifications, time periods, privacy, language, backup and feedback |
| `onboarding`, `tutorial` | Intro screens, habit selection and first-run guidance |
| `appearance` | Icons, artwork and appearance picker |
| `shared.calendar`, `shared.dialog` | Reusable calendar adapter, dialogs and popup menus |
| `shared.list`, `shared.layout`, `shared.format` | Shared rows, spacing and display formatting |
| `shared.navigation`, `shared.settings`, `shared.state` | Tab navigation, settings base screen and shared habit state |

Screens previously combined in `HabitProfileFragments.kt`, `HabitOverviewFragments.kt` and `HabitGuideFragments.kt` now have separate files. Domain rules remain in `domain/habit`; persistence remains in `data/habit`.

Navigation destination IDs, arguments, preference keys and habit records are unchanged. Navigation XML, Koin definitions and test imports point to the new packages. `ui/navigation/HabitFragmentFactory.kt` maps former Fragment class names to their new names before saved Fragment state is restored by MainActivity.

Do not place new feature-specific screens in the root `habit` package. Keep shared components under `shared` only when multiple features use them.
