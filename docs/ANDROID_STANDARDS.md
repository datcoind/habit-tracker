# Android Standards

Follow current Android best practices while respecting this repository's XML/ViewBinding foundation.

## Official Guidance

When guidance may have changed, check official docs before changing code or recommending upgrades:

- Android architecture: https://developer.android.com/topic/architecture
- UI layer and unidirectional data flow: https://developer.android.com/topic/architecture/ui-layer
- Views and XML layouts: https://developer.android.com/develop/ui/views/layout/declaring-layout
- Responsive/adaptive Views: https://developer.android.com/develop/ui/views/layout/responsive-adaptive-design-with-views
- ConstraintLayout: https://developer.android.com/develop/ui/views/layout/constraint-layout
- Localization: https://developer.android.com/guide/topics/resources/localization
- Security risks: https://developer.android.com/privacy-and-security/risks
- Performance: https://developer.android.com/topic/performance/measuring-performance
- Android vitals: https://developer.android.com/topic/performance/vitals
- Publishing: https://developer.android.com/studio/publish/
- Coroutines on Android: https://developer.android.com/kotlin/coroutines
- Lifecycle-aware Flow collection: https://developer.android.com/topic/libraries/architecture/coroutines
- ListAdapter: https://developer.android.com/reference/androidx/recyclerview/widget/ListAdapter
- DiffUtil: https://developer.android.com/reference/androidx/recyclerview/widget/DiffUtil
- Koin Android: https://insert-koin.io/docs/reference/koin-android/start/

## Kotlin

- Prefer Kotlin for new Android code.
- Use immutable data classes for state and models.
- Prefer `val` over `var`.
- Keep functions small and named by intent.
- Avoid nullable state when an empty value is clearer.
- Avoid magic strings and numbers. Use constants or resources.

## Coroutines

- Use structured concurrency.
- Never use `GlobalScope`.
- Launch UI work in `viewModelScope` or `lifecycleScope`.
- Repository suspend functions should be main-safe.
- Inject dispatchers for blocking I/O, CPU-heavy work, and testability.
- Prefer `withContext(dispatcherProvider.io)` inside data sources or repositories when doing blocking work.

Recommended dispatcher provider:

```kotlin
interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}
```

## Flow

- Use `StateFlow` for screen state.
- Use `SharedFlow` for one-time UI effects.
- Repository streams should expose `Flow<DomainModel>` or `Flow<List<DomainModel>>`.
- Do not expose `MutableStateFlow` or `MutableSharedFlow` outside the owner.
- Avoid collecting long-lived flows without lifecycle awareness.

UI collection:

```kotlin
override fun addObservers() {
    collect(viewModel.uiState) { state ->
        render(state)
    }

    collect(viewModel.effect) { effect ->
        handleEffect(effect)
    }
}
```

Use the local helpers in `ui/base/extension/Flows.kt` unless the task needs a custom lifecycle state.

## XML And ViewBinding

- XML + ViewBinding is the UI standard for this project.
- Do not introduce Compose unless the user requests it.
- Use Figma as design input, then implement with Android Views and XML.
- Prefer `ConstraintLayout` for complex or responsive screen layouts.
- Keep the view hierarchy shallow.
- Avoid absolute positioning and hard-coded screen-size assumptions.
- Keep binding access inside the view lifecycle.
- Normal fragments should extend `BaseFragment<Binding>`.
- Normal activities should extend `BaseActivity<Binding>`.
- Put view setup in `initView()`, listeners in `addEvent()`, and Flow collection in `addObservers()` or `addObserver()` based on the base class.

## ViewModel

- ViewModel should not hold `Context`, `Activity`, `Fragment`, `View`, or binding.
- ViewModel should not directly read `AppPrefers`, Firebase, Room DAO, Retrofit service, or Android utility classes.
- ViewModel should call use cases or domain repositories.
- Expose immutable flows only.
- Keep navigation, toast, snackbar, dialog, permission, and system intent actions as UI effects.

## RecyclerView

- Use `ListAdapter<T, VH>` with `DiffUtil.ItemCallback<T>` by default.
- Do not mutate lists submitted to the adapter.
- Use stable identity in `areItemsTheSame`.
- Use equality or field-level comparison in `areContentsTheSame`.
- Use `getItem(position)` in `onBindViewHolder`.
- Keep click callbacks as constructor parameters.

## Navigation

- Use the existing Navigation component setup.
- Keep navigation calls in Fragment or Activity, triggered by ViewModel effects.
- Do not navigate directly from ViewModel.
- Prefer generated directions when the project has Safe Args for the relevant graph. Otherwise use existing local navigation helpers.

## Koin

- Koin is the dependency injection standard.
- Register ViewModels in ViewModel modules.
- Register use cases as factories unless they hold shared state.
- Register repositories as singletons bound to domain interfaces.
- Register data sources according to lifetime: singleton for stateless shared sources, factory for short-lived objects.
- Do not call `get()` inside domain or ViewModel business functions.

## Room And Persistence

- DAO and entity types belong to Data.
- Domain and Presentation must not depend on Room entities.
- Map entity models to domain models before returning from repositories.
- Prefer Flow-returning DAO queries for observed data.
- Keep migrations explicit and tested when database schema changes.

## Resources

- User-visible strings belong in `strings.xml`.
- Dimensions belong in `dimens.xml` when reused.
- Colors belong in project color resources.
- Use clear resource names: `fragment_language`, `item_language`, `ic_language_selected`.

## Accessibility

- Add content descriptions for meaningful images and buttons.
- Mark decorative images as not important for accessibility when needed.
- Keep touch targets large enough for normal Android interaction.
- Do not rely only on color to communicate state.

## Security And Privacy

- Do not log secrets, tokens, personal data, install identifiers, or raw remote responses.
- Keep API keys and environment-specific values out of source unless they are intentionally public Android client keys.
- Treat analytics event names, remote-config keys, and preference keys as contracts.

## Dependency Updates

- Do not upgrade dependencies as part of unrelated work.
- Before changing Android, Kotlin, Gradle, Koin, Room, Firebase, or Navigation versions, check official release notes or documentation.
- Document why the update is needed and what verification was run.
