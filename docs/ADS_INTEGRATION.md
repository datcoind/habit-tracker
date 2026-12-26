# Ads, startup and navigation

## Modules and ownership

- `ads/`: reusable SDK (`com.ads.sdk`), per-placement banner/native/interstitial/reward controls, App Open, App Resume, UMP and paid-event tracking. Ported from `datu-text-on-photo`; no reference app credentials or signing files are copied.
- `app/.../ads/`: placement names, Remote Config models/mappers and Fragment wrappers. Place new placements in `AdUnit` and the corresponding config map. Separate reward/interstitial positions must have separate placement names even if they share an ad ID.
- `app/.../firebase/`: bundled and activated Remote Config, session events and screen tracking.
- `ui/navigation/ScreenNavigation.kt`: lifecycle-aware Navigation Component helpers. Navigation waits for RESUMED, ignores stale callbacks, and clears startup destinations when entering Main.

## Active Habit startup

The Activity uses `habit_nav_graph`, whose start destination is `habitSplashFragment`.
The older flavor-specific `SplashFragment` classes and `main_nav_graph` remain reference/base flows; they are not the active Habit startup.

`HabitSplashFragment` → **Today** when `HabitRepository.profile.finished` is true; otherwise → **Intro**. Splash is removed from the back stack after successful navigation. Intro and all existing Habit navigation destination IDs are preserved.

`HabitSplashViewModel` waits for two independent results: usable Remote Config and the current UMP consent callback. Both may finish in either order. Config initialization starts through `FirebaseSplashConfigRepository`; it retains the existing bounded Firebase fetch and activated/bundled offline fallback. An unresolved/failed initialization disables startup ads. Consent uses UMP `requestConsentInfoUpdate` and `loadAndShowConsentFormIfRequired`; no timer skips a consent form while the user reads it. `canRequestAds()` remains authoritative, including when an update error allows using valid existing consent.

Interstitial is requested only after both tasks finish and consent allows ads. `enable_ads`, `is_show_inter_splash`, `inter_splash.isShow`, configured IDs, and the saved network-enabled switch must also allow it. For new installs the local switch defaults on; an explicitly saved off value is retained. `nextgenDebug` routes through `AppNetworkAds`; `legacyDebug` has its own Google SDK bridge in `app/src/legacy`. The original `ads/` library is unchanged. Setting `is_show_inter_splash=false` skips this Habit startup ad; it does not substitute App Open.

Loading is bounded by `timeout_splash` (maximum 90 seconds). No-fill/load/show failure continues without an ad. A late loaded ad after timeout is closed. Once `show()` is handed to the SDK, the loading watchdog stops; startup waits for the close callback, or an explicit show-failure callback. Loaded/opened alone never navigate. Tokens reject callbacks from older attempts and prevent duplicate show/navigation. Load/show/navigation are tied to a RESUMED Splash view; backgrounding never displays an ad on another screen. Configuration recreation retains the startup ViewModel and does not repeat an in-progress consent request. Process restoration starts at Splash again before restoring ad-bearing destinations.

The screen follows the supplied reference APK's dark background, central logo, bottom highlights and loading bar using the app's new mark. Streak and weekly check-ins come from `CalculateHistoryUseCase`, current user timezone and first-day-of-week settings. Loading is indeterminate, not a simulated percentage. First-open Splash also preloads `native_intro` after both gates; the medium host and shimmer belong to each Intro Fragment, with an Activity-lifetime preload cache. Loading interstitials uses a dialog window following the existing ads module; the Activity layout contains only its NavHost. Returning finished profiles never preload it. There is no startup banner or inserted Language/legacy onboarding flow.

See `HABIT_SPLASH.md` for implementation files and verification.

See [Intro native and navigation interstitials](HABIT_NAVIGATION_ADS.md) for the active Habit flow. Every actual internal feature transition from Home onward, including confirmed Back, uses `inter_in_app`; opening/cancelling a dialog does not.

## Native Full (retained base flow)

It is the final pager page. Exclude it when consent/global ads/placement are disabled or ad IDs are empty. Other onboarding pages retain their configured order (1, 2, 3). An empty page configuration falls back to these three content pages.

Bind to the child view lifecycle, use cached preload or load if necessary, and display the shimmer while pending. There is no shimmer timer or loading timeout. Load/render failure goes to Main exactly once; an ad still loading does not automatically skip the page. Late failure while the page is offscreen waits until that child is RESUMED. Continue is always available and never intercepted by the ad CTA. App Resume and other fullscreen overlays are blocked while Native Full is selected; clearing the page restores normal behavior. SDK paid callbacks record revenue; page selection alone does not record an ad impression.

## Remote Config

`remote_config_defaults.xml` supplies usable values before Firebase I/O. Firebase's activated values persist between launches; failures retain the last usable config. Local initialization and fetch each have a bounded wait. Parse ad IDs and display config independently so one malformed payload does not discard the other. Scalar values validate against bundled/built-in fallbacks. Splash ad timeout is capped at 90 seconds.

| Key | Purpose |
| --- | --- |
| `enable_ads` | Global switch, combined with UMP consent |
| `is_show_language_reopen` | Base's existing reopen-language key |
| `is_show_language_screen_reopen` | Reference-compatible optional override of the base key |
| `is_show_onboard_screen` | Show onboarding after Language Dup |
| `is_show_inter_splash` | Enable Habit Splash interstitial; retained base graph chooses Interstitial instead of App Open |
| `timeout_splash` | Splash ad watchdog in milliseconds (default 15000) |
| `config_id_ads_debug`, `config_id_ads_release` | Placement maps: `bannerAds`, `interstitialAds`, `nativeAds`, `appOpenAds`, `rewardAds` |
| `config_ads_debug`, `config_ads_release` | Native/language/onboarding presentation configuration |

Debug bundled IDs are Google's demo units. Release bundled placement maps are empty; configure this app's production placements in Firebase before release. The base's existing Firebase identity and AdMob manifest placeholders are retained. Replace them when cloning for another app. Optional Adjust/Meta credentials in `ads/src/main/res/values/strings.xml` are empty; override them in app resources. Do not reuse another app's tokens. Blank providers are skipped without interrupting Firebase tracking.

## Back and insets

The active Habit Splash consumes back while preparation or fullscreen handoff is pending. Other destinations pop the Fragment NavController; screen-specific overrides bind to `viewLifecycleOwner`. Toolbar back follows the same Navigation helpers. Do not install Activity-lived callbacks from Fragments.

The activity root owns system-bar/display-cutout/IME padding using its original XML padding; bottom padding is `max(navigation bar, IME)`, never their sum. Children receive handled insets as zero. Do not add fixed status/navigation bar spacers or `fitsSystemWindows` to normal screens. Dialogs own separate windows and fit their bars/IME. Normal bars remain visible and use light icons for the base's dark background.

Official references: [edge-to-edge](https://developer.android.com/develop/ui/views/layout/edge-to-edge), [back callbacks](https://developer.android.com/guide/navigation/navigation-custom-back), [UMP](https://developers.google.com/admob/android/privacy).

## Smoke checks

Test fresh install, reopen with flag true/false, no network, malformed remote JSON, denied/failed UMP, native loaded before STARTED, load/render failure, pending shimmer without automatic skip, swiping away during pending native, rotation/locale recreation, process death, 3-button/gesture navigation, keyboard and display cutout. Verify Main cannot back into startup, dialog Cancel/Quit, and ordinary feature back. Use Firebase DebugView for first/reopen events and `screen_time`; use Ad Inspector/test units for impression/revenue callbacks.

## Premium simulation

Premium is available from Me. The local simulated purchase removes ads immediately and persists across restarts. All eligibility checks include Premium, and purchase clears cached/preloaded ads while preserving the saved network selection and ad switch. See [HABIT_PREMIUM.md](HABIT_PREMIUM.md) for UI, persistence, simulation limits and verification.
