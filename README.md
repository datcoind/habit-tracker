# Base Code XML Android

Android starter/base project using Kotlin, XML layouts, ViewBinding, Koin, Coroutines, Flow, AndroidX Lifecycle, Navigation, Room, Firebase, Glide, and RecyclerView.

This repository is intended to evolve toward MVVM with Clean Architecture while preserving the existing project form and base classes.

## Project Shape

- App module: `app`
- Ads SDK module: `ads` (`com.ads.sdk`)
- Next-Gen stack: `ads-nextgen`, `ads-network-core`, six Kotlin vendor providers and `ads-switch`.
- App variants: `nextgenDebug` uses the new stack; `legacyDebug` keeps the original `ads` module. See [running and switching networks](ads-switch/USAGE.md).
- Main package: `com.example.base`
- Base UI classes: `app/src/main/java/com/example/base/ui/base/ui`
- Flow/lifecycle helpers: `app/src/main/java/com/example/base/ui/base/extension/Flows.kt`
- DI modules: `app/src/main/java/com/example/base/di`
- Current UI features: `app/src/main/java/com/example/base/ui/fragments`
- Existing RecyclerView example: `LanguageAdapter` uses `ListAdapter` and `DiffUtil.ItemCallback`

## Required Docs

Agents must start with `AGENTS.md`, then read:

- `docs/ARCHITECTURE.md`
- `docs/ANDROID_STANDARDS.md`
- `docs/PROJECT_CONVENTIONS.md`
- `docs/FIGMA_XML_WORKFLOW.md`
- `docs/DESIGN_SYSTEM.md`
- `docs/SECURITY_PRIVACY.md`
- `docs/OBSERVABILITY.md`
- `docs/NETWORKING.md`
- `docs/LOCALIZATION.md`
- `docs/PERFORMANCE.md`
- `docs/RELEASE_CHECKLIST.md`
- `docs/TESTING.md`
- `docs/GIT_CONVENTION.md`
- `docs/AGENT_WORKFLOW.md`

## Startup, Ads And Artwork

See [ads integration](docs/ADS_INTEGRATION.md) for placement configuration, consent, offline defaults, Native Full error handling, tracking, back and insets. The active Habit startup is Splash → Intro for new users, or Splash → Today after setup. Splash waits for Remote Config and UMP before requesting its interstitial; closing the ad continues navigation. See [Habit Splash](docs/HABIT_SPLASH.md). The retained base graph is separate. Screens use Fragment Navigation Component.

Premium is available from **Me → Go Premium**. Continue performs a local simulated purchase, immediately removes ads and retains Premium after restarting the app. No charge or subscription is created. See [Premium simulation](docs/HABIT_PREMIUM.md).

Debug defaults use Google demo ad units; release defaults have no placement IDs. Configure this app's own AdMob, Firebase and optional tracking credentials before distribution.

See [app artwork](docs/APP_ARTWORK.md) for the workflow to create and integrate a raster 512×512 icon, three onboarding images and a 1024×500 feature graphic after app features are complete. This base still uses generic placeholders.

## Architecture Target

New and modified code should follow MVVM with Clean Architecture:

- UI renders immutable state from ViewModel.
- ViewModel depends on use cases or domain repositories, not data sources, prefs, Android utils, or Firebase APIs directly.
- Domain contains business rules and repository interfaces.
- Data implements repositories and maps DTO/entity models into domain models.
- Koin wires dependencies.

The current codebase contains legacy shortcuts. Do not refactor unrelated legacy code unless the user requests it.

## Figma To XML

Figma is used for UI handoff. Implementation remains Android XML with ViewBinding and the existing base classes.

Read `docs/FIGMA_XML_WORKFLOW.md` before implementing any Figma-provided screen, component, or visual change.

## Build And Verification

Common commands:

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```

Use targeted Gradle tasks when the change is small. For documentation-only changes, Markdown review and link/topic checks are enough.

## Official References

- Android app architecture: https://developer.android.com/topic/architecture
- Android UI layer: https://developer.android.com/topic/architecture/ui-layer
- Android Views and XML layouts: https://developer.android.com/develop/ui/views/layout/declaring-layout
- Responsive/adaptive Views: https://developer.android.com/develop/ui/views/layout/responsive-adaptive-design-with-views
- ConstraintLayout: https://developer.android.com/develop/ui/views/layout/constraint-layout
- Android localization: https://developer.android.com/guide/topics/resources/localization
- Android security risks: https://developer.android.com/privacy-and-security/risks
- Android performance: https://developer.android.com/topic/performance/measuring-performance
- Android vitals: https://developer.android.com/topic/performance/vitals
- Android publishing: https://developer.android.com/studio/publish/
- Kotlin coroutines on Android: https://developer.android.com/kotlin/coroutines
- RecyclerView `ListAdapter`: https://developer.android.com/reference/androidx/recyclerview/widget/ListAdapter
- RecyclerView `DiffUtil`: https://developer.android.com/reference/androidx/recyclerview/widget/DiffUtil
- Koin Android: https://insert-koin.io/docs/reference/koin-android/start/
- Figma Dev Mode: https://help.figma.com/hc/en-us/articles/15023124644247-Guide-to-Dev-Mode
- Figma Inspecting: https://help.figma.com/hc/en-us/articles/22012921621015-Guide-
- Firebase Analytics events: https://firebase.google.com/docs/analytics/android/events
- Firebase Crashlytics: https://firebase.google.com/docs/crashlytics/android/get-started

Habit UI package map: [HABIT_PACKAGES.md](docs/HABIT_PACKAGES.md).

## Product & Market Analysis

- [PRODUCT_MARKET_ANALYSIS.md](PRODUCT_MARKET_ANALYSIS.md)
- Build APK: [habit-tracker_v1.0.0-nextgen-debug.apk](app/build/outputs/apk/nextgen/debug/habit-tracker_v1.0.0-nextgen-debug.apk)
