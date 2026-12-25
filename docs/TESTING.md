# Testing

Testing should match the risk of the change. Do not add broad test infrastructure for a tiny docs change, but do test business logic, coroutine behavior, persistence, and navigation when those areas change.

## Verification Ladder

Use the smallest verification set that gives real confidence:

1. Documentation-only: Markdown review, link/topic scan, `git status --short`.
2. Domain or mapper logic: targeted unit tests.
3. Coroutine, Flow, or ViewModel logic: coroutine tests with deterministic dispatchers.
4. Repository or persistence logic: repository tests, fake data sources, Room tests when schema/query behavior changes.
5. Navigation or UI behavior: instrumentation, screenshot, manual run, or `assembleDebug` based on risk.
6. Security, privacy, analytics, localization, networking, or performance behavior: targeted review plus focused tests or manual checks.
7. Shared base classes, Gradle, dependencies, release config, or app startup: broader `test`, `lint`, and assemble checks.

## Common Commands

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```

Use targeted tasks when available:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

## Unit Tests

Use unit tests for:

- Use cases.
- Mappers.
- Domain rules.
- Repository behavior with fake data sources.
- ViewModel state transitions.

Keep domain tests Android-free.

## Coroutine And Flow Tests

Use `kotlinx-coroutines-test` for coroutine and Flow behavior.

Test expectations:

- Inject test dispatchers.
- Avoid real delays.
- Assert emitted state order when order matters.
- Cancel collectors when the test ends.
- Do not rely on wall-clock timing.

Preferred shape:

```kotlin
@Test
fun `loads items and exposes them in state`() = runTest {
    val repository = FakeFeatureRepository(items = listOf(featureItem))
    val viewModel = FeatureViewModel(ObserveFeatureItemsUseCase(repository))

    assertEquals(listOf(featureItem.toUiModel()), viewModel.uiState.value.items)
}
```

## ViewModel Tests

ViewModel tests should verify:

- Initial state.
- Loading state.
- Success state.
- Error state.
- One-time effects such as navigation.
- User actions call the expected use case.

Do not test Android view binding from ViewModel tests.

## Repository Tests

Repository tests should verify:

- Data source calls.
- Mapping from DTO/entity to domain model.
- Error conversion.
- Flow behavior when local data changes.

Use fakes for local and remote data sources unless the task specifically changes Room, Firebase, or network integration.

## Room Tests

When Room schema, DAO query, or migration behavior changes:

- Test DAO insert/read/update/delete behavior.
- Test migrations for existing user data.
- Keep Room entities inside Data tests.

## UI Tests

Use UI or instrumentation checks when a change affects:

- Navigation.
- Runtime permissions.
- Dialog behavior.
- Critical rendering.
- Activity or Fragment lifecycle.
- Edge-to-edge/insets behavior.

For small XML-only edits, `assembleDebug` plus manual inspection may be enough when automated UI tests do not exist.

## Documentation-Only Verification

For Markdown-only work:

```bash
find . -maxdepth 4 -type f -name '*.md' | sort
rg -n "MVVM|Clean Architecture|Flow|Coroutine|DiffUtil|Koin|GIT_CONVENTION" AGENTS.md README.md docs
rg -n "PLACEHOLDER_MARKER" AGENTS.md README.md docs
git status --short
```

The placeholder scan should produce no matches in final project-facing docs.

## Production Concern Checks

When relevant, add these checks:

- Security/privacy: verify no secrets, tokens, personal data, or unsafe logs were added.
- Observability: verify event names and parameters match `docs/OBSERVABILITY.md`.
- Localization: verify user-visible strings are in resources and default `values/strings.xml` is complete.
- Performance: verify RecyclerView lists use `ListAdapter`, image sizes are reasonable, and startup work is not moved onto the main thread.
- Release: run release checklist before handing off a release build.
