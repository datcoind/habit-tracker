# Ads and startup integration

Approved scope: port the ads SDK and startup ads/tracking from datu-text-on-photo into this XML/ViewBinding base. Keep the base package, Firebase project and preference keys. Use Fragment Navigation Component.

## Implementation
- [x] Copy ads module (source, resources and tests only); wire Gradle and mediation dependencies. Keep provider credentials empty until configured for the new app.
- [x] Port ad configuration, mappers, eligibility and bundled/cached Remote Config fallback. Preserve existing base remote keys through aliases.
- [x] Port startup language/onboarding ads and event names. Enforce 1 → 2 → 3 → native full order, preload full at page 2; native load/render failure goes to Main; shimmer has no timer.
- [x] Centralize window insets at the activity root, lifecycle-scope back callbacks, block startup back and show exit dialog on Main.
- [x] Track resumed screen name/time; avoid background time and parent/child pager duplication.
- [x] Document runtime configuration and post-feature raster artwork workflow; remove verified unused scaffolding.
- [ ] Run SDK/app unit tests, assembleDebug and lintDebug; inspect navigation, fallback, lifecycle and resources.

## Verification focus
Consent denied; RC initialization/fetch failure; native result before STARTED; process/view recreation; duplicate ad callbacks; IME and repeated insets; back from pager siblings.

## Execution notes
Work in the user-designated checkout; no commits or branch operations requested. User approved implementation of the above behavior.

## Verification record

- Standalone Kotlin/JUnit execution: 48 focused tests passed (ads eligibility, fullscreen state, native resume-refresh, Remote Config scalar fallback and key compatibility, Native Full completion, button colors, splash format switch, inset padding and pager order). Android-dependent SDK instrumentation was not run.
- AAPT2 resource compilation passed for app and ads resources. XML parsing/resource-name checks passed; Markdown links and git diff whitespace checks passed.
- Gradle assembleDebug, lintDebug and both module unit-test tasks were attempted but could not start: FileLockContentionHandler could not determine a usable wildcard IP inside this sandbox. No APK/full build/lint success is claimed.
- Fresh code review found process-restoration consent initialization and offscreen native failure navigation issues; both addressed. First-open/new-process restoration restarts Splash; configuration recreation after initialization retains Navigation state. Native completion waits for its own child view lifecycle to be RESUMED.
- Device smoke checks remain to be run in an Android environment with Gradle/device access.

Native Full update: removed the 10-second shimmer watchdog at user request. Only load/render failure automatically continues to Main; Continue remains available.
