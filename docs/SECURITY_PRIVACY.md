# Security And Privacy

Use this file for permissions, secrets, storage, logging, privacy, and sensitive data.

## Official References

- Android security risks: https://developer.android.com/privacy-and-security/risks
- Android data and file security risks: https://developer.android.com/privacy-and-security/risks
- Firebase Crashlytics customization: https://firebase.google.com/docs/crashlytics/android/customize-crash-reports

Check official docs before changing security-sensitive behavior.

## Core Rules

- Do not log secrets, tokens, email addresses, phone numbers, location, advertising IDs, raw server responses, or personal data.
- Do not commit private keys, signing files, service account files, production secrets, or local environment files.
- Do not store sensitive data in plain SharedPreferences.
- Do not put sensitive data in Intent extras unless the target is trusted and explicit.
- Do not expose internal files through broad `FileProvider` paths.
- Do not request permissions unless the feature needs them.
- Do not add WebView file access, JavaScript bridges, or mixed content without a focused security review.

## Storage

Use the least sensitive storage that fits the data:

- UI preferences: normal preference storage is acceptable.
- Tokens, credentials, or personal identifiers: use encrypted storage or platform-backed secure storage.
- Cache: keep it clearable and non-sensitive.
- External storage: avoid sensitive data.

When adding a new key:

- Define a clear constant name.
- Document whether it is user data, app state, cache, or analytics config.
- Preserve backwards compatibility for existing users.

## Permissions

Before adding a permission:

- Confirm the feature requires it.
- Prefer scoped platform APIs that avoid broad permissions.
- Request at runtime only when the user reaches the feature.
- Explain denied and permanently denied states in UI.
- Keep permission handling in Presentation, not Domain.

## Logging

Rules:

- Logs must be useful in debug and safe in release.
- Never log request authorization headers.
- Never log full payloads that may contain user data.
- Redact identifiers when logs are needed.
- Prefer structured event names over free-form personal data.

## Analytics And Crash Reports

- Do not send personal data as analytics parameters.
- Do not put unique values directly in exception messages.
- Use Crashlytics custom keys for bounded diagnostic context.
- Clear user identifiers when a user logs out or privacy settings require it.
- Honor user consent requirements when adding new tracking.

## Network Security

- Use HTTPS for remote APIs.
- Do not bypass certificate validation.
- Do not disable hostname verification.
- Do not add cleartext traffic unless the user explicitly approves a debug-only need.
- Keep auth refresh and retry behavior bounded.

## Review Checklist

Before handoff:

- No secrets or private files were added.
- No unsafe logs were added.
- No sensitive data is stored in plain text.
- Permissions are justified and scoped.
- Analytics and Crashlytics data avoid personal data.
- Release builds do not enable debug-only diagnostics.
