# Premium screen and simulated purchase

Open **Me → Go Premium** (blue crown button below Backup). `PremiumFragment` follows the supplied APK’s hero image, dark background, three benefit rows and blue Continue button. The whole page scrolls on smaller screens. The close button stays accessible. English and Vietnamese strings are provided.

The displayed **199,000 VND/year** is a mock price. Continue activates Premium immediately without Google Play, a charge, a trial, an automatically renewing subscription or a purchase analytics event. Both the button area and explanatory text identify the simulation. The existing `billing/` module is not connected or modified.

`PremiumViewModel` prevents concurrent purchases and supports retry after a storage failure. `LocalPremiumRepository` atomically persists the local flag in `premium_simulation_v1` / `active` before publishing its StateFlow. Relaunching the app preserves the entitlement. Clearing app data removes this local simulation state; it is not a server or Play entitlement and cannot restore across devices.

## Ad behavior

* Application startup applies persisted Premium before any ad initialization.
* `AppNetworkAds` includes the live Premium flag in its consent gate and combines it with the existing user-enabled switch. Disabling ads invalidates router requests and cached handles. Switching networks cannot bypass Premium.
* `PremiumAdsObserver` publishes eligibility and clears helper/preload caches. The saved ad-network selection and enabled preference are preserved.
* `MainActivity` finishes Intro’s native session, releases cached interstitials/loading dialogs and bypasses ad navigation after activation. An already displayed SDK fullscreen keeps its normal terminal callback.
* Splash policy, Intro preload, all navigation/back gates and both Next-Gen/Legacy providers respect Premium. Legacy behavior is gated at the app integration layer; the original `ads/` module is unchanged.

## Verification

Unit tests cover success, double taps, pending purchase, existing Premium and failure/retry. Device tests use a unique Premium preferences file and isolated Habit storage; they never activate Premium for the user’s real app data. They cover purchase from Me, disabled duplicate purchase, cached ad release, navigation/back without ads after activation and Activity restart, persisted entitlement, Intro native suppression, real router disable on restored entitlement, and close without purchase. Ad callbacks are controlled; no paid checkout or live ad fill is required.
