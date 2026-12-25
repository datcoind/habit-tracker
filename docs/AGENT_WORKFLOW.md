# Agent Workflow

Use this workflow for every task in this repository.

## 1. Understand Scope

Read the user's request carefully and identify whether the task is:

- Documentation-only.
- UI screen change.
- ViewModel/state change.
- Domain/data change.
- Dependency/build change.
- Figma-to-XML UI implementation.
- Design system/resource change.
- Security/privacy-sensitive change.
- Analytics/Crashlytics/observability change.
- Networking/API change.
- Localization/language change.
- Performance-sensitive change.
- Release/build handoff.
- Bug diagnosis.
- Git operation.

Do not expand the task into a project-wide refactor.

## 2. Inspect Current State

Run read-only checks first:

```bash
git status --short
find . -maxdepth 3 -type f -name '*.md' | sort
rg -n "class .*ViewModel|BaseFragment|BaseActivity|ListAdapter|DiffUtil|module \\{" app/src/main/java
```

Read nearby files before editing. Prefer existing project helpers and base classes.

For Figma UI work, also read `docs/FIGMA_XML_WORKFLOW.md` before touching XML, drawable, style, or Fragment files.

For production-facing work, read the matching focused doc before editing:

- UI tokens/resources: `docs/DESIGN_SYSTEM.md`
- Permission, storage, privacy, logging risk: `docs/SECURITY_PRIVACY.md`
- Analytics, crash, logs, tracking: `docs/OBSERVABILITY.md`
- API, DTO, auth, retry, cache: `docs/NETWORKING.md`
- Strings, locale, language screen, RTL: `docs/LOCALIZATION.md`
- Startup, memory, RecyclerView, images, jank: `docs/PERFORMANCE.md`
- Release build or store handoff: `docs/RELEASE_CHECKLIST.md`

## 3. Check Official Docs When Needed

Use official sources when the task depends on current Android behavior, dependency versions, APIs, or recommendations.

Good sources:

- Android Developers: `developer.android.com`
- Kotlin: `kotlinlang.org`
- Koin: `insert-koin.io`
- Firebase: `firebase.google.com`
- Gradle: `gradle.org`
- Figma Help: `help.figma.com`
- Firebase: `firebase.google.com`
- Google Play publishing: `developer.android.com/studio/publish`

Do not rely on stale memory for "latest" Android, Kotlin, Gradle, Koin, Room, Navigation, or Firebase guidance.

## 4. Plan The Change

Before editing, decide:

- Which files are in scope.
- Which layer each new class belongs to.
- Which existing base class or helper applies.
- Which tests or verification commands are needed.
- Whether any user-owned worktree changes overlap.

For multi-file changes, update the user with a short plan.

## 5. Implement

Implementation rules:

- Keep changes small and focused.
- Follow MVVM and Clean Architecture for new and touched code.
- Keep UI thin.
- Keep business logic out of Fragment and Activity.
- Keep Android framework out of Domain.
- Use Koin for dependencies.
- Use Flow/Coroutine with lifecycle awareness.
- Use `ListAdapter` and `DiffUtil` for RecyclerView lists.
- Convert Figma UI into XML/ViewBinding, not Compose.
- Keep design tokens in Android resources.
- Keep user-visible text localizable.
- Avoid logging secrets or personal data.
- Track important events through the project analytics wrapper.
- Keep network DTOs out of Domain and Presentation.
- Check performance impact for startup, lists, images, and repeated work.
- Preserve existing behavior unless the task asks for behavior change.

## 6. Verify

Run the smallest useful verification set.

Documentation-only:

```bash
find . -maxdepth 4 -type f -name '*.md' | sort
rg -n "MVVM|Clean Architecture|Flow|Coroutine|DiffUtil|Koin|GIT_CONVENTION" AGENTS.md README.md docs
git status --short
```

Code changes:

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```

Use targeted Gradle tasks when the change is narrow.

## Artwork after features

For app completion/release artwork, follow `APP_ARTWORK.md` and deliver actual raster assets, integration and verification. Keep starter placeholders until the actual features and app identity are known.

## 7. Git

Follow `docs/GIT_CONVENTION.md`.

Before staging:

```bash
git status --short
git diff
```

Stage only task-related files. Do not commit, push, rebase, merge, or create a pull request unless requested.

## 8. Final Response

Keep the handoff concise and concrete:

- State what changed.
- List important files.
- List verification run.
- Mention anything not run.
- Mention any commit hash if created.

Never claim verification passed unless the command was run and passed.
