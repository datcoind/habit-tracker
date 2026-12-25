# Agent Instructions

This file is the required entry point for every agent working in this repository.

## Read This First

Before editing source code, read these files in order:

1. `AGENTS.md`
2. `README.md`
3. `docs/ARCHITECTURE.md`
4. `docs/ANDROID_STANDARDS.md`
5. `docs/PROJECT_CONVENTIONS.md`
6. `docs/FIGMA_XML_WORKFLOW.md`
7. `docs/DESIGN_SYSTEM.md`
8. `docs/SECURITY_PRIVACY.md`
9. `docs/OBSERVABILITY.md`
10. `docs/NETWORKING.md`
11. `docs/LOCALIZATION.md`
12. `docs/PERFORMANCE.md`
13. `docs/RELEASE_CHECKLIST.md`
14. `docs/TESTING.md`
15. `docs/GIT_CONVENTION.md`
16. `docs/AGENT_WORKFLOW.md`

If a task touches only documentation, still read `docs/GIT_CONVENTION.md` and `docs/AGENT_WORKFLOW.md`.

## Project Direction

This is an Android XML/ViewBinding project. New and modified code should move toward MVVM with Clean Architecture:

- Presentation: `Activity`, `Fragment`, adapter, UI state, UI event, UI effect, `ViewModel`.
- Domain: use cases, repository interfaces, domain models, business rules.
- Data: repository implementations, local/remote data sources, DTO/entity models, mappers.
- DI: Koin modules.

Do not introduce Jetpack Compose, Hilt, Dagger, RxJava, or another architecture framework unless the user explicitly requests it.

Figma is the design handoff source for UI tasks. Android implementation still uses XML layouts, ViewBinding, and the existing base screen classes. Do not convert a Figma design into Compose unless the user explicitly changes the UI technology.

## Local Style Comes First

Follow the project form before inventing a new one:

- Normal screens should extend `BaseFragment<T : ViewBinding>` or `BaseActivity<T : ViewBinding>`.
- Dialogs and bottom sheets should use the existing base dialog classes.
- Collect Flow from UI with the existing helpers in `ui/base/extension/Flows.kt` or with lifecycle-aware `repeatOnLifecycle`.
- Register dependencies in the existing Koin module style under `di/`.
- Use `ListAdapter` with `DiffUtil.ItemCallback` for RecyclerView lists.

Inspect nearby files before naming classes, packages, functions, resources, or DI definitions.

## Legacy Code Policy

Some current code does not yet follow Clean Architecture. Treat the docs as the target for new and modified work, not as permission to refactor the whole app.

When a task touches legacy code:

- Preserve existing behavior.
- Improve only the area required by the user's task.
- Do not move packages project-wide.
- Do not rewrite old screens just because a cleaner structure exists.
- Ask before changing public contracts, navigation behavior, storage keys, analytics names, or remote-config keys.

## Android Standards

Use Kotlin, Coroutines, Flow, AndroidX Lifecycle, ViewBinding, Navigation, Room, Koin, and RecyclerView according to `docs/ANDROID_STANDARDS.md`.

For APIs, dependencies, or Android guidance that may have changed, check official documentation before making a recommendation or change.

## Figma And XML

For UI work based on Figma, follow `docs/FIGMA_XML_WORKFLOW.md`.

Use Figma to inspect spacing, typography, colors, components, states, constraints, and assets. Implement the result with Android XML, ViewBinding, resources, and responsive View layouts. Preserve Android behavior, lifecycle, accessibility, localization, and responsiveness over blind pixel copying.

## Production Standards

For production-grade work, also follow:

- `docs/DESIGN_SYSTEM.md` for Figma tokens, colors, typography, spacing, styles, and XML resources.
- `docs/SECURITY_PRIVACY.md` for permissions, secrets, storage, logging, privacy, and sensitive data.
- `docs/OBSERVABILITY.md` for analytics, Crashlytics, logs, screen tracking, and non-fatal errors.
- `docs/NETWORKING.md` for API, DTO, error, retry, timeout, auth, and cache conventions.
- `docs/LOCALIZATION.md` for strings, language resources, locale behavior, and RTL.
- `docs/PERFORMANCE.md` for startup, memory, lists, images, XML hierarchy, and Android vitals.
- `docs/RELEASE_CHECKLIST.md` before release builds, signing, upload, or store handoff.

## Ads, Startup And Artwork

For ads/startup/back/insets/tracking tasks, read `docs/ADS_INTEGRATION.md` and preserve its placement/event contracts. Use Fragment Navigation Component; do not add another Activity-based screen flow. Keep consent gating and offline Remote Config fallbacks.

When app features are finished or the user requests final app assets, follow `docs/APP_ARTWORK.md`: create a raster 512×512 icon, three feature-based onboarding images (descriptive text above screenshot/feature image), and a 1024×500 feature graphic. Integrate runtime assets and verify them. Do not generate generic final branding while the base still lacks product features.

## Project Skill Files

Do not add project-local Codex skill files by default. This repository's agent contract lives in `AGENTS.md` and `docs/`. Add a real Codex skill only when the user wants a reusable workflow shared across multiple repositories or installed into Codex itself.

## Testing And Verification

Run verification proportional to the change:

- Documentation-only: review Markdown content, links, required topics, and git status.
- Domain/data logic: run targeted unit tests.
- Coroutine/Flow or ViewModel behavior: run coroutine and ViewModel tests.
- Persistence or navigation changes: run integration, instrumentation, or assemble checks when practical.

Never claim a build, lint, or test passed unless you ran it and saw the result.

## Git Safety

Follow `docs/GIT_CONVENTION.md`.

Always inspect `git status --short` before staging or committing. Existing uncommitted changes are user-owned unless you can prove you created them. Never reset, revert, overwrite, delete, rebase, push, or create a pull request unless the user asked for that action.

## Definition Of Done

Work is complete only when:

- The requested scope is implemented.
- No unrelated refactor is included.
- Project conventions are followed.
- Verification has been run or the reason it was not run is clearly stated.
- The final response lists changed files and verification.
