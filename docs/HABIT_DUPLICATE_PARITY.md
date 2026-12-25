# Existing habits in Create

## Reference and requested behavior

The supplied APK 1.4.0 identifies an existing preset by its name in the active habit list. `BuildInHabitActivity$mAdapter$2$1.convert` replaces the enter arrow with a blue check. `BuildInHabitActivity.onItemClick` opens `HabitAlreadyExitDialog`. The original dialog also allows another copy; the user's explicit instruction is stricter: do not create the same active habit again.

Create now keeps the check, displays whether the existing habit is scheduled on the selected Today date, and offers Cancel or Edit existing. There is no create-anyway bypass. Presets repeated across categories resolve to the same existing habit. Dates are passed from Today through Create to its category list. A day outside Repeat displays that the habit exists but is not scheduled for that day; it does not create another habit.

Identity follows the reference's name rule, with case-insensitive matching and collapsed whitespace. Renaming a habit changes its name identity, as in the reference. This does not attempt semantic matching between differently named habits. Archived habits do not block creating an active replacement; restoring one is blocked if it would collide with an active habit. Existing duplicate records are preserved, not merged or deleted automatically.

## Implementation

- `app/src/main/java/com/example/base/domain/habit/HabitIdentity.kt`: shared name matching and typed duplicate failure.
- `app/src/main/java/com/example/base/data/habit/LocalHabitRepository.kt`: enforce uniqueness within the write mutex for save, add and restore. Setup reuses an existing name. Updating the same id remains valid; records stay intact.
- `app/src/main/java/com/example/base/ui/fragments/habit/HabitCreateFragment.kt`: selected-day badge, reference blue check, edit existing.
- `app/src/main/java/com/example/base/ui/fragments/habit/HabitHomeFragment.kt`: forward selected date.
- `app/src/main/java/com/example/base/ui/fragments/habit/HabitEditFragment.kt`, `HabitViewModel.kt`: remove duplicate bypass and handle a duplicate discovered during a save race.
- `app/src/main/res/layout/item_habit_preset.xml`, `values*/create_habit_strings.xml`: explicit accessible text and localized copy.
- `HabitDuplicatePersistenceTest.kt`, `HabitDuplicateUiTest.kt`: concurrent persistence, rename, restore and selected-day UI regressions.

No preference keys or backup fields changed. No existing habit is removed by this feature.

## Verification

The regression first reproduced 12 duplicate records from 12 concurrent saves and an invalid rename overwriting the second habit name. After the fix, both persistence tests pass. The device UI test verifies both selected-day labels and that Edit existing uses the original habit id without adding a record.

Build and final verification are recorded in [timezone and status verification](TIMEZONE_REPEAT_STATUS.md). Evidence: [initial failures](../artwork/review/timezone/duplicate-red.log), [persistence checks](../artwork/review/timezone/duplicate-green.log), [UI check](../artwork/review/timezone/ui-duplicate.log).
