# Architecture

This project targets MVVM with Clean Architecture while keeping the current Android XML/ViewBinding style.

## Ads Integration Boundary

`ads` is a separate reusable Android library module. `app/.../ads` and startup UI adapt its callbacks/configuration to the app. Consent, Firebase initialization and tracking remain platform integration concerns; new feature business logic still follows the domain/data rules below. See `ADS_INTEGRATION.md` for runtime contracts. Empty sample repository and Main ViewModel scaffolding have been removed; create real feature dependencies when needed.

## Current Reality

The app already has useful foundations:

- `BaseActivity`, `BaseFragment`, base dialog, and base bottom sheet classes.
- Flow collection helpers in `ui/base/extension/Flows.kt`.
- Koin modules in `di/`.
- RecyclerView adapters using `ListAdapter` and `DiffUtil`.

Some current ViewModels still depend directly on application, prefs, or utility classes. Treat that as legacy. Apply this architecture to new work and to legacy files only when they are inside the requested scope.

## Layers

### Presentation

Contains:

- XML layouts and ViewBinding.
- `Activity`, `Fragment`, dialog, bottom sheet.
- RecyclerView adapters.
- `ViewModel`.
- `UiState`, `UiEvent`, and `UiEffect` models.

Responsibilities:

- Render immutable UI state.
- Send user actions to ViewModel.
- Collect Flow with lifecycle awareness.
- Navigate, show dialogs, request permissions, and interact with Android UI APIs.

Presentation may depend on Domain. It must not depend directly on Data implementations, Room DAO, Retrofit service, Firebase API, or raw preference storage.

### Domain

Contains:

- Use cases.
- Repository interfaces.
- Domain models.
- Business rules.

Responsibilities:

- Express app behavior in Android-free Kotlin.
- Coordinate business operations through repository interfaces.
- Keep reusable rules out of ViewModels.

Domain must not depend on Android framework, Koin, Room, Firebase, Retrofit, or Presentation.

Use cases are required for business rules, I/O orchestration, and behavior reused by more than one ViewModel. A use case is optional for trivial UI-only formatting that does not cross a layer boundary.

### Data

Contains:

- Repository implementations.
- Local and remote data sources.
- DTOs, Room entities, cache models.
- Mappers between data models and domain models.

Responsibilities:

- Read and write data.
- Hide persistence, network, remote config, and preference details behind domain repository interfaces.
- Convert DTO/entity/cache models into domain models before returning them.

Data may depend on Domain interfaces and models. Data must not depend on Presentation.

### Dependency Injection

Koin is the DI framework for this project.

Responsibilities:

- Declare repository implementations, use cases, ViewModels, data sources, database, and service dependencies.
- Keep module names discoverable by feature or responsibility.
- Avoid service locator calls from business logic.

## Dependency Rule

Dependencies point inward:

```text
Presentation -> Domain <- Data
          DI wires all concrete objects
```

Allowed examples:

- `LanguageViewModel` depends on `ObserveLanguagesUseCase`.
- `ObserveLanguagesUseCase` depends on `LanguageRepository`.
- `LanguageRepositoryImpl` depends on `LanguageLocalDataSource`.
- Koin creates `LanguageRepositoryImpl` and binds it to `LanguageRepository`.

Disallowed examples:

- ViewModel reads `AppPrefers` directly for business data.
- ViewModel calls Firebase Remote Config directly.
- Domain imports `android.content.Context`.
- Repository returns Room entities to the UI.

## Feature Data Flow

Use unidirectional data flow:

```text
User action -> Fragment -> ViewModel -> UseCase -> Repository -> DataSource
Data result -> Repository -> UseCase -> ViewModel -> UiState -> Fragment
One-time action -> UiEffect -> Fragment navigation/dialog/toast
```

The Fragment should be thin. It binds views, handles clicks, submits lists, collects state/effects, and delegates logic to ViewModel.

## ViewModel State Model

Use:

- `StateFlow<FeatureUiState>` for persistent screen state.
- `SharedFlow<FeatureUiEffect>` for one-time effects such as navigation, toast, snackbar, or dialog.
- Explicit functions for user actions, such as `onContinueClick()` or `onLanguageSelected(item)`.

Do not expose mutable flows from ViewModel.

```kotlin
data class FeatureUiState(
    val isLoading: Boolean = false,
    val items: List<FeatureItemUiModel> = emptyList(),
    val errorMessage: String? = null
)

sealed interface FeatureUiEffect {
    data object NavigateBack : FeatureUiEffect
    data class ShowMessage(val message: String) : FeatureUiEffect
}
```

## Error Handling

Use explicit domain results for expected failures:

```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val throwable: Throwable, val message: String? = null) : AppResult<Nothing>
}
```

Keep raw exception handling near data boundaries. Convert errors to UI state or UI effects in ViewModel.

## Legacy Migration

Do not start broad migrations. When a task touches a legacy file:

- Keep behavior stable.
- Move logic behind a use case or repository only if that file is already in scope.
- Prefer small bridges over large package moves.
- Add tests around changed business logic when practical.
