# Observability

Use this file for analytics, Crashlytics, logs, screen tracking, and non-fatal errors.

## Official References

- Firebase Analytics events: https://firebase.google.com/docs/analytics/android/events
- Firebase Crashlytics setup: https://firebase.google.com/docs/crashlytics/android/get-started
- Firebase Crashlytics custom reports: https://firebase.google.com/docs/crashlytics/android/customize-crash-reports
- Android vitals: https://developer.android.com/topic/performance/vitals

## Project Context

The project already has Firebase-related classes and `TrackEvent`. Prefer the existing tracking wrapper before calling Firebase APIs directly from UI code.

## Event Naming

Use lowercase snake case:

```text
screen_view
language_selected
onboarding_next_clicked
subscription_offer_shown
ad_impression
```

Rules:

- Event names are contracts.
- Do not create duplicate names that differ only by case.
- Keep names stable after release.
- Use recommended Firebase events when they match the behavior.
- Keep custom event names short and product-readable.

## Event Parameters

Use lowercase snake case:

```text
screen_name
item_id
source
result
error_code
language_code
```

Rules:

- Do not send personal data.
- Do not send long free-form text.
- Do not send raw exception messages as analytics parameters.
- Use bounded enums when possible, such as `success`, `failure`, `cancelled`.

## Screen Tracking

Normal screens should be tracked through the existing base screen behavior when possible. If adding custom screen tracking:

- Use stable screen names.
- Prefer class-derived names only if product reporting accepts them.
- Avoid logging the same screen multiple times for one visible entry.
- Keep navigation tracking in Presentation.

## Crashlytics

Use Crashlytics for:

- Fatal crash reports.
- Non-fatal exceptions that represent real product issues.
- Small diagnostic custom keys.
- Breadcrumb context through Analytics when enabled.

Rules:

- Do not record expected validation errors as non-fatal crashes.
- Do not attach personal data.
- Keep custom keys bounded and low-cardinality.
- Do not exceed Crashlytics custom-key limits.
- Use hashed or anonymous user identifiers only when approved.

## App Logs

Rules:

- Debug logs should help local development.
- Release logs must not expose sensitive data.
- Prefer event/error wrappers over scattered log calls.
- Remove noisy logs before handoff.

## Android Vitals

Monitor production health using:

- User-perceived crash rate.
- User-perceived ANR rate.
- Excessive wake locks.
- Startup issues.
- Slow rendering.
- Low memory kills.
- Permission denials.

When a task may affect vitals, mention the risk and verification in the handoff.

## Handoff Checklist

Before finishing observability work:

- Event names are stable and lowercase snake case.
- Parameters avoid personal data.
- Crashlytics custom keys are bounded.
- Non-fatal reports represent actionable errors.
- Debug-only logging is not shipped as release noise.
- Final response lists new or changed events.

## Implemented startup events

`TrackEvent` mirrors the reference event contract: `splash_view`/`splash_ss_view`, `language_1_view`/`language_1_ss_view`, `language_2_view`/`language_2_ss_view`, `ob1_view`/`ob1_ss_view`, `ob2_view`/`ob2_ss_view`, `ob3_view`/`ob3_ss_view`, `ob_fullscreen_view`/`ob_fullscreen_ss_view`. The `_ss_view` family means reopen after first-open completion, including the third and later launches; it is not a literal install counter. Click events are `language_1_click_language`, `language_2_click_next`; Splash interstitial show uses `inter_splash_view`; Main uses `main_view`.

Deduplication resets with each process foreground session. First-open completion changes only on successful navigation to Main. Base screen tracking records `screen_view` with class name, a lowercase class event once per session, and `screen_time` (`screen_name`, `screen_class`, `duration_ms`) on pause. The onboarding shell is excluded from screen time; only the RESUMED pager child is counted. Duration covers the resumed UI interval, not background time. Firebase automatic Activity screen reporting is disabled to avoid duplicate host screen events.

SDK paid-event listeners route banner, native, interstitial, reward, App Open and App Resume revenue to `TrackingUtils`/Firebase (`paid_ad_impression`), with optional Adjust/Meta when configured. Page view is separate from ad impression; never emit paid events just for opening a screen.

## Habit Intro positions

Habit Intro logs `intro_0` (wake time), `intro_1` (sleep time), `intro_2` (personal targets), `intro_3` (first habit), `intro_4` (time goal), and `intro_5` (plan generation/result). Events use `TrackEvent.logEventOncePerSession` when the Fragment is RESUMED; Back, rotation, and locale recreation do not duplicate a position within the same foreground session. `IntroFragment` and the retained `WakeTimeFragment` represent the same first position (`intro_0`). Skipped positions emit no event; a finished profile redirected to Home emits no Intro event. Existing base screen/time tracking remains unchanged.
