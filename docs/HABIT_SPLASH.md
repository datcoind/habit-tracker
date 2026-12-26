# Habit Splash

The active launcher graph starts at `habitSplashFragment`. This is separate from the old base `main_nav_graph` and flavor-specific `SplashFragment` examples.

## Flow

1. Start usable Remote Config initialization and the current UMP consent update independently.
2. Wait for both results, regardless of their completion order. Do not initialize/request advertising before both gates pass. A consent form is never skipped by the ad loading timeout.
3. On a profile that will enter Intro, preload `native_intro` once after both prerequisites; the fixed medium host is reused across Intro steps. Finished profiles skip this preload. Request `inter_splash` when consent permits, Remote Config enables it, and the local ads switch is enabled. The selected Next-Gen network needs its own placement/configuration; missing credentials/IDs fail without blocking navigation. `is_show_inter_splash=false` disables the Habit Splash ad rather than selecting App Open.
4. Load/show only from a resumed Splash view. Show each loaded handle once. While the fullscreen ad is opening/open, stop the load watchdog and wait for SDK dismissal or show failure.
5. Close → Today if the Habit profile has completed setup, otherwise → Intro. Pop Splash so Back cannot return to it.
6. On no-fill/load/show failure or `timeout_splash` (capped at 90s), continue without the ad. Ignore and release late loaded handles. Preserve the last usable/bundled Remote Config when fetching fails offline.

Ads are enabled by default only when no local enabled choice has been saved. An explicitly saved disabled setting remains disabled. Release has no demo-ID fallback. Debug uses the existing demo placement IDs. No publisher account identifiers or test consent decisions are fabricated.

## Files

- UI: `app/src/main/java/com/example/base/ui/fragments/habit/splash/HabitSplashFragment.kt` and `HabitSplashViewModel.kt`.
- Layout/copy: `fragment_habit_splash.xml`, `values/splash_strings.xml`, `values-vi/splash_strings.xml`.
- Config boundary: `domain/startup/SplashConfigRepository.kt`, `data/startup/FirebaseSplashConfigRepository.kt`.
- SDK boundary: `ads/startup/SplashAds.kt`; flavor-specific `SplashAdsProvider.kt` uses either the existing Next-Gen router or the legacy Google SDK. The original `ads/` module is unchanged.
- DI: `di/StartupModule.kt` and flavor factories.
- Entry/restore: `habit_nav_graph.xml`, `MainActivity.kt`, `MyApplication.kt`. Fresh process restoration re-enters Splash; ordinary Activity recreation retains the current Fragment/ViewModel, including consent already in progress.

Visual reference: the user-provided decoded APK's `res/layout/activity_splash.xml`, `bg_splash.xml`, and `feature/main/SplashActivity`, plus a device capture during this task. The implementation uses the current app's own icon, dark background, centered mark, bottom highlights and progress indicator. Streak and weekly check-ins are calculated from real records with `CalculateHistoryUseCase`, the user's current local date and their first-day-of-week setting. There is no fake percentage or inserted legacy Language/onboarding flow.

## Verification

```bash
bash gradlew :app:assembleNextgenDebug :app:assembleLegacyDebug \
  :app:testNextgenDebugUnitTest :app:testLegacyDebugUnitTest \
  :app:assembleNextgenDebugAndroidTest --max-workers=2
```

`HabitSplashViewModelTest` covers task ordering, declined consent, disabled config, missing consent callback, consent single-flight, dismissal-only continuation, load timeout and late callbacks, timeout cap, duplicate callbacks, show failure, Activity recreation and real highlights.

`HabitSplashFlowUiTest` exercises the same gate and navigation on a device with controlled fake config/consent/ad callbacks. It snapshots and asserts existing Habit profile/records are unchanged. It never calls a real ad SDK or changes consent choices. Real publisher-side UMP message eligibility, ad fill and revenue require the publisher's configured app/placement IDs and a separate live SDK smoke check.

Official SDK references:
- https://developers.google.com/admob/android/next-gen/privacy
- https://developers.google.com/admob/android/next-gen/interstitial
- https://developers.google.com/admob/android/interstitial

### Observed results (2026-12-26)

Both `assembleNextgenDebug` and `assembleLegacyDebug` succeeded. Unit tests passed: Next-Gen 103, legacy 109, including 19 Splash ViewModel cases in each variant. The final `HabitSplashFlowUiTest` run passed all 9 tests on the connected physical phone, including background/resume and Activity recreation during consent, SDK opening and fullscreen display. Existing Habit profile and records were asserted unchanged after every UI case. The Next-Gen debug APK was installed with `adb install -r`; app data was retained. The device screenshot was visually reviewed at `/tmp/habit-splash-device-preview.png`.

These device flow tests use fake SDK callbacks. Real publisher-side consent-message configuration, ad fill and paid callbacks were not validated by those tests. No consent decision was selected automatically.

Intro and feature-navigation additions: [HABIT_NAVIGATION_ADS.md](HABIT_NAVIGATION_ADS.md).

Native medium/shimmer containers are owned by each Intro Fragment. The preload cache is shared for the current Activity lifetime. Feature interstitial loading uses a separate `AdLoadingDialog`, not UI embedded in `activity_main.xml`.
