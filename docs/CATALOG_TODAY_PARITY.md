# Create catalogue, Today and history parity

## Reference and scope

The user-supplied 1.4.0 APK supplies the 18 category definitions, ordered preset membership, XML strings and drawable resources. The installed reference on the physical phone is 1.3.9. Catalogue names, descriptions, icons and editor defaults are checked through its ordinary UI. Evidence is under `artwork/review/catalog-audit/`. Minor version differences remain possible.

The old curated set of 6 categories / 12 presets has been replaced by the full 18-category / 102-preset catalogue. A preset can appear in several categories; each category retains its own order and row color cycle. Choosing a preset starts its own habit type, schedule, day part and goal, rather than imposing the type of the Create your own tab. Duplicate names offer editing the existing habit or opening a new draft.

## Catalogue inventory

| Category | Presets |
|---|---:|
| Habits in trend | 12 |
| Essential habits | 13 |
| Eat & drink healthily | 11 |
| Keep active & get fit | 15 |
| Ease stress | 11 |
| Gain self-discipline | 8 |
| Good morning | 7 |
| Before sleep routine | 10 |
| Master productivity | 8 |
| Tidy life | 11 |
| Leisure moments | 14 |
| Stay connected | 8 |
| Explore your new self | 12 |
| Stronger mind | 8 |
| Be an interesting person | 6 |
| Budget money | 7 |
| Treasure pet time | 5 |
| Get through quarantine | 11 |

The category icons and all 102 child icons are mapped individually to the imported APK vectors. Shape matching against the on-device screenshots has a unique best result for every child. The artwork selector already contained 205 icons; validation now accepts its final five icons as well. Category translations are imported from the source XML locales. Preset names/descriptions observed in English use English fallback; this task does not claim full new translation of that content.

## Behavior changes

- Today: Morning, Afternoon, Evening, conditional Long-term, All. Anytime habits are included in the three daily part views, matching the inspected `gr5.d` grouping. All shows actual groups; finished/day-off rows move after unfinished rows within their group. Month/year habits belong to Long-term.
- Calendar: recycled horizontal week pages, date picker, selected-date restoration across recreation and navigation, configurable first weekday and return-to-Today action. Only nearby pages are inflated.
- Editor: preset defaults, matching icons/colors, shortcut to time-period settings, an explicit date for one-time tasks and hidden daily-goal controls where the reference does not use them. One-time tasks stay overdue until completed.
- History: actual habit icons, day-part groups, schedule-aware selected-day records, four statistic cards including Perfect Days, and completion rate over historical scheduled occurrences rather than only today.
- Streak: the inspected `mc0` code counts consecutive calendar dates with all scheduled habits settled; unfinished today preserves yesterday's streak. `fr5` and `k51` show that day-off status 2 is included with finished status 1 for scheduled completion/achievement counts. Unscheduled calendar gaps do not invent streak days. The new domain tests cover these cases.
- Finishing a day's full schedule emits a UI effect to show the streak confirmation. Opening a screen alone does not trigger it.
- Schedule edits retain earlier effective settings in an optional `scheduleHistory` JSON field. Existing preference keys and old backups remain readable. Historical check-ins use the goal that applied on their date. Reminder delivery also respects flexible-period quota completion.

## Broader audit and limits

The existing Journey catalogue (12 journeys / 68 task descriptions), local progress, backup validation, reminder preferences, achievements and Me navigation are included in regression checks. Original cloud account sync, published-store rating, support-email delivery and original billing are not configured services in this app. The previously documented simplified Journey coaching schedule is not certified identical to all original daily stages. Schedule history can preserve edits from this update onward; it cannot reconstruct settings overwritten by earlier builds. Visual matching is assessed against captured states, not a claim of pixel identity for every device or state.

## Changed areas

- `ui/fragments/habit/HabitPresetCatalog.kt`, `HabitCreateFragment.kt`, `HabitEditorViewModel.kt`, editor/Home/history/detail/record controllers and the new week adapter.
- `domain/habit/TodaySchedule.kt`, `HistorySummary.kt`, `HabitScheduleHistory.kt`, habit model and validation.
- `data/habit/HabitJson.kt`, local habit persistence and reminder eligibility.
- Home/preset/editor XML, catalogue strings/locales and day-part vector icons.
- Catalogue/flow, schedule/history and persistence regression tests.

## Verification

- `bash gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:lintDebug`: BUILD SUCCESSFUL. 57 unit tests, zero failures/errors. Lint: zero errors and 339 warnings. The newly observed English-only preset strings explicitly use default-language fallback; category translations are present in the source locales.
- Installed the debug app and test APK on the physical phone with `adb install -r`; existing app data was preserved. No emulator was started.
- Physical-phone data checks: 8 tests passed, covering all 102 preset resources and restorable drafts, legacy data, progress/skip/notes, effective schedule history after reload, Journey catalogue/progress and validated backup round trip.
- Physical-phone UI: `HabitCatalogFlowTest#weekSwipeTodayReturnCategoryNavigationAndRecreationWork`, OK (1 test, 4.673 seconds). Week swipe, Today return, all 18 category destinations/counts and recreation passed.
- Physical-phone regression: `ReferenceNavigationSmokeTest`, OK (1 test, 5.912 seconds). Journey/detail, History tabs, Me/settings/time periods, Backup and recreation passed.
- Reference catalogue evidence: 18 groups, 102 unique presets, 177 group memberships and 102 editor-default captures. The machine-readable `artwork/review/catalog-audit/catalog-manifest.json` records their mapping. Duration labels such as 12h are converted to minutes for persistence/timers.
- Final app screenshots were inspected for Today, Create, the trend list and the fasting draft (Evening, Duration 12 h), under `artwork/review/catalog-audit/app/`. No draft was saved during this audit.
- Reminder delivery was not waited for, and no production account service was exercised. The original Journey coaching-stage parity limit above still applies.

APK: `app/build/outputs/apk/debug/base_v1.0.0-debug.apk`.

No release, upload, commit or push was performed.
