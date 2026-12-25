# Ads, startup and navigation

## Modules and ownership

- `ads/`: reusable SDK (`com.ads.sdk`), per-placement banner/native/interstitial/reward controls, App Open, App Resume, UMP and paid-event tracking. Ported from `datu-text-on-photo`; no reference app credentials or signing files are copied.
- `app/.../ads/`: placement names, Remote Config models/mappers and Fragment wrappers. Place new placements in `AdUnit` and the corresponding config map. Separate reward/interstitial positions must have separate placement names even if they share an ad ID.
- `app/.../firebase/`: bundled and activated Remote Config, session events and screen tracking.
- `ui/navigation/ScreenNavigation.kt`: lifecycle-aware Navigation Component helpers. Navigation waits for RESUMED, ignores stale callbacks, and clears startup destinations when entering Main.

## Startup

First install: Splash → Language → Language Dup → Onboarding 1 → 2 → 3 → Native Full → Main.

Reopen: Splash → Main unless `is_show_language_reopen` is true. `is_show_onboard_screen` controls onboarding after Language Dup. First open is persisted only after navigation to Main succeeds. After process death, the host deliberately restarts Splash to initialize consent/config/ads before restoring placements. Ordinary configuration/locale recreation after startup preserves the destination.

Splash waits for bounded Remote Config initialization and UMP in parallel. UMP remains authoritative: no ad requests before `canRequestAds`. It preloads Language native on the first install regardless of the reopen flag; Language preloads Language Dup; Language Dup preloads OB1; OB1 preloads OB3; OB2 preloads Native Full. Splash chooses Interstitial or App Open using `is_show_inter_splash`, and initializes App Resume.

Main contains example home banner/native hosts, preloads the in-app interstitial, and exposes UMP privacy choices when required. Returning from privacy choices re-runs Splash to re-evaluate consent and all placements together. App-specific features and their ad triggers are added later; do not invent ad interruptions on every click.

## Native Full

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
| `is_show_inter_splash` | Choose Interstitial instead of App Open on Splash |
| `timeout_splash` | Splash ad watchdog in milliseconds (default 15000) |
| `config_id_ads_debug`, `config_id_ads_release` | Placement maps: `bannerAds`, `interstitialAds`, `nativeAds`, `appOpenAds`, `rewardAds` |
| `config_ads_debug`, `config_ads_release` | Native/language/onboarding presentation configuration |

Debug bundled IDs are Google's demo units. Release bundled placement maps are empty; configure this app's production placements in Firebase before release. The base's existing Firebase identity and AdMob manifest placeholders are retained. Replace them when cloning for another app. Optional Adjust/Meta credentials in `ads/src/main/res/values/strings.xml` are empty; override them in app resources. Do not reuse another app's tokens. Blank providers are skipped without interrupting Firebase tracking.

## Back and insets

`MainActivity` blocks system back on Splash, both startup Language screens and the onboarding shell. Main shows one exit dialog. Other destinations pop the Fragment NavController; screen-specific overrides bind to `viewLifecycleOwner`. Toolbar back follows the same Navigation helpers. Do not install Activity-lived callbacks from Fragments.

The activity root owns system-bar/display-cutout/IME padding using its original XML padding; bottom padding is `max(navigation bar, IME)`, never their sum. Children receive handled insets as zero. Do not add fixed status/navigation bar spacers or `fitsSystemWindows` to normal screens. Dialogs own separate windows and fit their bars/IME. Normal bars remain visible and use light icons for the base's dark background.

Official references: [edge-to-edge](https://developer.android.com/develop/ui/views/layout/edge-to-edge), [back callbacks](https://developer.android.com/guide/navigation/navigation-custom-back), [UMP](https://developers.google.com/admob/android/privacy).

## Smoke checks

Test fresh install, reopen with flag true/false, no network, malformed remote JSON, denied/failed UMP, native loaded before STARTED, load/render failure, pending shimmer without automatic skip, swiping away during pending native, rotation/locale recreation, process death, 3-button/gesture navigation, keyboard and display cutout. Verify Main cannot back into startup, dialog Cancel/Quit, and ordinary feature back. Use Firebase DebugView for first/reopen events and `screen_time`; use Ad Inspector/test units for impression/revenue callbacks.
