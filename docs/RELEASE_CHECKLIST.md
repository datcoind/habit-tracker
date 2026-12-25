# Release Checklist

Use this file before release builds, signing, Play Store upload, or external distribution.

## Official References

- Publish your app: https://developer.android.com/studio/publish/
- Prepare for release: https://developer.android.com/studio/publish/preparing
- Android vitals: https://developer.android.com/topic/performance/vitals

## Before Release Work

Check:

- `git status --short` is clean or contains only approved release changes.
- Version name and version code are correct.
- Release notes are prepared.
- Environment and Firebase config match the target release.
- No debug-only feature flags are enabled.
- No test ads, test API endpoints, or staging keys are used in production.

## Build Configuration

Verify:

- Release build is not debuggable.
- Signing config is correct.
- R8/minify/resource shrinking settings are intentional.
- ProGuard/R8 keep rules cover reflection, serialization, Firebase, ads, and libraries used by the app.
- Mapping files are kept for crash symbolication.
- App Bundle is used for Google Play release when required.

## App Quality

Run the release verification set selected for the change:

```bash
./gradlew test
./gradlew lint
./gradlew assembleRelease
```

Use project-specific bundle tasks when configured:

```bash
./gradlew bundleRelease
```

If release tasks are unavailable or signing is local-only, state that clearly in the handoff.

## Manual Smoke Test

Smoke test:

- Fresh install.
- App startup and splash.
- Language selection.
- Onboarding.
- Main screen.
- Back navigation.
- Network unavailable state if relevant.
- Remote config defaults.
- Ads behavior if release includes ads.
- Analytics/Crashlytics sanity in debug or staging when possible.

## Privacy And Security

Confirm:

- No secrets are committed.
- No sensitive data is logged.
- Permissions match product need.
- Privacy disclosures match collected data.
- Crashlytics and Analytics collection behavior matches consent requirements.

## Artwork And Startup

- Replace base launcher/onboarding placeholders using `APP_ARTWORK.md`.
- Verify icon 512×512 and feature graphic 1024×500; capture actual feature screens.
- Configure app-owned release placement IDs, AdMob application ID, Firebase and optional Adjust/Meta values; release bundled placement maps are empty by default.
- Run the startup/back/insets/ad smoke cases in `ADS_INTEGRATION.md`.

## Store Handoff

Prepare:

- App Bundle or APK path.
- Version name and version code.
- Release notes.
- Mapping file path.
- Tester track or rollout target.
- Known risks and verification performed.

## Do Not Do Without User Approval

- Upload to Play Console.
- Push git tags.
- Create public release notes.
- Increase rollout percentage.
- Change signing config.
- Rotate production keys.

## Final Release Handoff

Include:

- Build artifact generated.
- Commands run and results.
- Version name and version code.
- Signing/build variant used.
- Smoke tests performed.
- Files changed.
- Known risks or skipped checks.
