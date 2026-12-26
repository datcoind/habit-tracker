# Intro native medium and Habit navigation interstitials

## Intro

`native_intro` is a separate native placement. Native preloads begin only after the startup Remote Config and consent gates. On unfinished profiles, `is_show_language_screen=true` routes Splash → Language → Language Dup → Intro: Splash preloads `native_language` (large), Language preloads `native_language_dup` (large), and Language Dup preloads `native_intro` (medium). When the flag is false, Splash routes directly to Intro and preloads `native_intro` itself. Finished profiles use `is_show_language_screen_reopen` independently and continue from Language Dup to Home without preloading Intro. Language screens are excluded from feature interstitials. Next-Gen native display reuses an in-flight preload instead of starting a duplicate request. All preloads respect the global ads, consent, Premium, local network and placement switches. Locale-driven Activity recreation may require the destination to request a replacement native.

Splash/Language Dup preload Intro only when the Habit profile has not finished Intro. The gateway still enforces global ads, placement, consent and network eligibility. This also works when the Splash interstitial itself is disabled.

Each Intro Fragment owns its medium native container and shimmer in `fragment_habit_guide.xml`, beneath the fixed input/Next areas. `activity_main.xml` contains only the NavHost. An Activity-lifetime `IntroNativeAds` preload cache exposes loading/availability state; the Fragment binds the cached SDK native view into its own container. The same SDK view is detached and reattached across Intro steps, without another load or SDK registration. The native is not inserted into a scrolling list or overlaid on controls. While the keyboard is visible the host temporarily collapses to preserve input space. It reappears without loading/rendering another ad. Completing setup or destroying the host releases the ad.

A finished profile goes directly from Splash to Today and never requests `native_intro`. If someone exits before completing setup, the next launch still has Intro and may preload its native again. This uses the same `profile.finished` routing rule as Splash rather than the retained base graph's unrelated `AppPrefers.firstOpen` value.

Native loading/failure never blocks Next. Disabled/unavailable/unsupported native formats hide the slot. Paid events and impression tracking remain the responsibility of the SDK/provider. Preload alone is not reported as an impression.

## Navigation

From Today/Home onward, every actual internal navigation attempts `inter_in_app`: feature screens, bottom tabs, toolbar Back, system Back, and navigation after confirming a dialog. The new coordinator does not apply the old helper's 15-second interval. A loaded ad is consumed once; dismissal continues the original navigation once. The next screen preloads the next interstitial.

Opening/cancelling a dialog or popup, changing a filter, ticking a habit, typing, selecting the current tab, and dismissing the keyboard do not change screens and do not trigger interstitials. In particular, Editor's unsaved-changes dialog remains the first response to Back. Cancel stays without an ad; confirming discard enters the ad gate and then pops. Existing navigation/save/delete behavior is preserved.

Startup/Intro transitions are excluded. System permission dialogs, file/share sheets and other apps are not internal NavController navigation. Exiting the root task with no previous screen does not create a new ad placement.

The coordinator preloads an interstitial at feature destinations. If a navigation arrives while loading, a non-cancelable fullscreen `AdLoadingDialog` waits at most 8 seconds. The white background, centered spinner/text and 500 ms handoff follow the existing ads module's `LoadingAdsDialog` / `InterstitialAdControl` pattern. This is a separate dialog window, never an Activity-layout overlay. Load/show failure or no fill continues without an ad. Once `show()` is handed to the SDK the loading watchdog stops; only SDK dismissal/show failure continues. Load and dismissal callbacks received in the background wait for RESUMED. Double taps, repeated Back and stale callbacks cannot navigate or show twice. Destroying the Activity cancels its pending continuation instead of operating on another host.

Changing the selected network invalidates the cached interstitial before the next transition. Google Next-Gen uses `AppNetworkAds`; legacy has its own source-set bridge. The original `ads/` module is unchanged.

## Remote Config

Add `native_intro` to the active `config_id_ads_debug` / `config_id_ads_release` payload and keep `inter_in_app` enabled when desired:

```json
{
  "nativeAds": {
    "native_intro": { "adIds": ["YOUR_NATIVE_ID"], "isShow": true }
  },
  "interstitialAds": {
    "inter_in_app": { "adIds": ["YOUR_INTERSTITIAL_ID"], "isShow": true }
  }
}
```

Merge these entries with existing placements; do not replace the rest of the publisher's config. The new gate intentionally ignores `inter_in_app.intervalBetweenInterstitial`; other existing helpers retain their behavior. `enable_ads`, UMP and the local network-enabled switch still control eligibility. Debug defaults include Google's native demo ID for the new placement. Release defaults remain empty. An activated/remote payload omitting `native_intro` disables it, so update Firebase too. Other networks need their own `placements.native_intro` / `placements.inter_in_app` values and existing CMP/auction requirements in `ad_networks.json`.

## Main files

- `ads/habit/HabitAdGateway.kt`: SDK-neutral native and interstitial boundary.
- Flavor-specific `ads/habit/HabitAdsProvider.kt`: real SDK requests/registration/paid callbacks.
- Next-Gen `MediumNativeBinder.kt`: compact horizontal registered native assets.
- `ui/navigation/HabitAdsController.kt`: interstitial cache, loading-dialog timeout and navigation continuation.
- `ads/habit/IntroNativeAds.kt`: first-open native preload cache and loading state; no Fragment container/shimmer references.
- `ui/dialog/ads/AdLoadingDialog.kt` and `dialog_habit_ad_loading.xml`: SDK-independent loading dialog built on the app's `BaseDialog`.
- `ui/navigation/HabitNavigation.kt`: feature forward/back helpers, including atomic pop/fallback batches.
- `domain/ads/NavigationAdGate.kt`: single-use transition and first-open preload rules.
- `MainActivity.kt`: destination preload and system Back integration. `activity_main.xml` contains only its NavHost.
- `HabitGuideFragment.kt`, `fragment_habit_guide.xml`: Fragment-owned native host/shimmer, IME visibility and view-lifecycle cleanup.
- Habit feature Fragments, shared tabs/settings, and Ad network Back: route real navigation through the shared gate.

## Verification

`NavigationAdGateTest` covers double taps, one-use handles, timeout, late callbacks, no timer during SDK opening/display, host cancellation, no frequency throttle and first-open native eligibility.

`HabitNavigationAdsUiTest` uses a separate temporary habit store and fake ad callbacks. It checks Splash preload, Fragment ownership of native/shimmer, real dialog loading windows, native reuse across Intro, keyboard behavior, no returning-user native, forward/toolbar/system Back, dialog cancel/confirm, no ads on filters, tabs, pending-load Back, late results, background/resume and cache invalidation on network changes. It restores the original repository bindings and asserts the real user's records/profile did not change. `HabitSplashFlowUiTest` explicitly disables feature-ad gateways to keep its independent startup checks deterministic.

Run both app variants' assemble/unit tests plus `assembleNextgenDebugAndroidTest`. Device UI checks do not validate publisher account configuration, actual fill or SDK revenue.

Official references:
- https://developers.google.com/admob/android/next-gen/native
- https://developers.google.com/admob/android/next-gen/native/advanced
- https://developer.android.com/reference/kotlin/androidx/navigation/NavHostController

### Observed verification after Fragment/dialog correction (2026-12-26)

- Both `assembleNextgenDebug` and `assembleLegacyDebug`: successful.
- Unit tests: Next-Gen 110; legacy 116; no failures/errors.
- Physical-device UI tests: all 19 passed (10 native/navigation and 9 Splash cases). Controlled SDK callbacks verified actual dialog windows, Fragment ownership, native reuse/keyboard behavior, toolbar/system Back, confirmation cancel/confirm, background callbacks and network cache invalidation.
- `activity_main.xml` has exactly one child, the NavHost. Native/shimmer views are in `fragment_habit_guide.xml`; loading UI is in `dialog_habit_ad_loading.xml` using the app's BaseDialog.
- Existing user Habit profile/records were asserted unchanged. Publisher ad fill/revenue was not tested; no consent decision was automated.
