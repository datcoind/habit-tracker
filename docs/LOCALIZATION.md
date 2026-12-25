# Localization

Use this file for strings, language resources, locale behavior, and RTL support.

## Official References

- Android localization: https://developer.android.com/guide/topics/resources/localization
- String resources: https://developer.android.com/guide/topics/resources/string-resource.html
- App resources: https://developer.android.com/guide/topics/resources/providing-resources

## Core Rules

- Put user-visible text in `res/values/strings.xml`.
- Do not hard-code user-facing text in Kotlin or XML.
- Keep a complete default `res/values/strings.xml`.
- Localized resource files may contain partial translations, but defaults must contain every string.
- Use plurals for quantity-dependent text.
- Use formatting placeholders for dynamic values.
- Provide translator comments for strings that need context.

## String Naming

Use names based on feature and purpose:

```xml
<string name="language_title">Choose language</string>
<string name="language_continue_button">Continue</string>
<string name="onboarding_next_button">Next</string>
<string name="common_retry">Retry</string>
```

Rules:

- Use lowercase snake case.
- Prefix by feature when the text is feature-specific.
- Use `common_` only for genuinely shared strings.
- Do not reuse the same string resource for different meanings just because the English text matches.

## Dynamic Text

Use placeholders:

```xml
<string name="download_progress">%1$d%% downloaded</string>
```

Rules:

- Use positional placeholders.
- Use plurals for counts.
- Do not concatenate translated strings in Kotlin.
- Format numbers, dates, and currencies with locale-aware APIs.

## Figma Text

When implementing Figma:

- Treat Figma text as source copy, then move it into `strings.xml`.
- Check that button and title containers support longer translations.
- Avoid fixed-width text containers unless truncation is intended.
- Use `tools:text` for preview-only sample text.

## RTL

Rules:

- Use start/end instead of left/right.
- Use `paddingStart` and `paddingEnd`.
- Use `layout_constraintStart_toStartOf` and `layout_constraintEnd_toEndOf`.
- Check icons that imply direction, such as arrows.
- Keep numbers, codes, and brand names readable.

## Language Selection

This project has language-related screens and utilities. Before changing locale behavior:

- Inspect `LanguageUtils`.
- Inspect language fragments and adapter.
- Preserve existing stored language keys.
- Avoid restarting activities unless the UX requires it.
- Test first launch and settings language changes.

## Testing

Check:

- Unsupported locale falls back to default resources.
- Long translations do not overlap.
- RTL layout direction works for Arabic or another RTL locale.
- Dynamic placeholders are ordered correctly.
- Language selection persists after app restart.

## Handoff Checklist

- User-visible strings are resources.
- Default resources are complete.
- Plurals are used for counts.
- Placeholder strings use positional formatting.
- RTL-sensitive layouts use start/end.
- Language behavior was verified or the reason it was not run is stated.
