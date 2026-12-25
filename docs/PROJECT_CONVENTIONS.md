# Project Conventions

This file defines the default class forms for new code in this repository.

## Package Layout

Root package: `com.example.base`

Preferred feature-oriented layout for new features:

```text
com.example.base
  data
    feature
      local
      remote
      mapper
      model
      repository
  domain
    feature
      model
      repository
      usecase
  ui
    fragments
      feature
  di
```

If nearby code already uses a flatter structure, keep the task small and choose the least disruptive location. Do not move existing packages project-wide.

## Screen Form

Fragments should follow the existing `BaseFragment` form:

```kotlin
class FeatureFragment : BaseFragment<FragmentFeatureBinding>() {

    private val viewModel: FeatureViewModel by viewModel()
    private val adapter = FeatureAdapter(::onItemClick)

    override fun getViewBinding(): FragmentFeatureBinding {
        return FragmentFeatureBinding.inflate(layoutInflater)
    }

    override fun initView() {
        binding.recyclerView.adapter = adapter
    }

    override fun addEvent() {
        binding.buttonContinue.setOnClickListener {
            viewModel.onContinueClick()
        }
    }

    override fun addObservers() {
        super.addObservers()
        collect(viewModel.uiState, ::render)
        collect(viewModel.effect, ::handleEffect)
    }

    private fun render(state: FeatureUiState) {
        adapter.submitList(state.items)
    }

    private fun handleEffect(effect: FeatureUiEffect) {
        when (effect) {
            FeatureUiEffect.NavigateBack -> findNavController().popBackStack()
        }
    }

    private fun onItemClick(item: FeatureItemUiModel) {
        viewModel.onItemClick(item)
    }
}
```

Use `BaseActivity` for normal activities:

```kotlin
class MainActivity : BaseActivity<ActivityMainBinding>() {
    override fun createBinding(): ActivityMainBinding {
        return ActivityMainBinding.inflate(layoutInflater)
    }
}
```

## XML Layout Form

For new screen XML created from Figma, prefer this shape:

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <TextView
        android:id="@+id/tvTitle"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:text="@string/feature_title"
        android:textAppearance="@style/TextAppearance.App.Title"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

Use `0dp` match constraints inside `ConstraintLayout` when a view should fill constrained space. Use `wrap_content` for content-sized views. Avoid `match_parent` for children inside `ConstraintLayout`.

## Figma Naming To Android Naming

- Figma screen frame `Language / Setup` -> `fragment_language.xml`, `LanguageFragment`.
- Figma component `Primary Button` -> reusable style or layout include when repeated.
- Figma layer `Title` -> `tvTitle`.
- Figma layer `Continue Button` -> `btnContinue`.
- Figma layer `Language List` -> `rvLanguage`.
- Figma icon `ic-close` -> `ic_close.xml` or exported asset name `ic_close`.

Normalize names into Android resource format: lowercase, underscores, no spaces, no slash characters.

## ViewModel Form

```kotlin
class FeatureViewModel(
    private val observeItemsUseCase: ObserveFeatureItemsUseCase,
    private val submitItemUseCase: SubmitFeatureItemUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeatureUiState())
    val uiState: StateFlow<FeatureUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<FeatureUiEffect>()
    val effect: SharedFlow<FeatureUiEffect> = _effect.asSharedFlow()

    init {
        observeItems()
    }

    fun onItemClick(item: FeatureItemUiModel) {
        viewModelScope.launch {
            submitItemUseCase(item.id)
        }
    }

    private fun observeItems() {
        viewModelScope.launch {
            observeItemsUseCase()
                .collect { items ->
                    _uiState.update { state ->
                        state.copy(items = items.map { it.toUiModel() })
                    }
                }
        }
    }
}
```

## UI Models

```kotlin
data class FeatureUiState(
    val isLoading: Boolean = false,
    val items: List<FeatureItemUiModel> = emptyList(),
    val errorMessage: String? = null
)

data class FeatureItemUiModel(
    val id: String,
    val title: String,
    val isSelected: Boolean
)

sealed interface FeatureUiEffect {
    data object NavigateBack : FeatureUiEffect
    data class ShowMessage(val message: String) : FeatureUiEffect
}
```

## Use Case Form

```kotlin
class ObserveFeatureItemsUseCase(
    private val repository: FeatureRepository
) {
    operator fun invoke(): Flow<List<FeatureItem>> {
        return repository.observeItems()
    }
}
```

Use `operator fun invoke()` for use cases.

## Repository Form

Domain interface:

```kotlin
interface FeatureRepository {
    fun observeItems(): Flow<List<FeatureItem>>
    suspend fun submitItem(id: String)
}
```

Data implementation:

```kotlin
class FeatureRepositoryImpl(
    private val localDataSource: FeatureLocalDataSource,
    private val remoteDataSource: FeatureRemoteDataSource
) : FeatureRepository {

    override fun observeItems(): Flow<List<FeatureItem>> {
        return localDataSource.observeItems()
            .map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun submitItem(id: String) {
        remoteDataSource.submitItem(id)
    }
}
```

## Mapper Form

```kotlin
fun FeatureEntity.toDomain(): FeatureItem {
    return FeatureItem(
        id = id,
        title = title,
        isSelected = isSelected
    )
}

fun FeatureItem.toUiModel(): FeatureItemUiModel {
    return FeatureItemUiModel(
        id = id,
        title = title,
        isSelected = isSelected
    )
}
```

Keep mappers close to the model boundary they cross.

## Adapter Form

```kotlin
class FeatureAdapter(
    private val onItemClick: (FeatureItemUiModel) -> Unit
) : ListAdapter<FeatureItemUiModel, FeatureAdapter.FeatureViewHolder>(DiffCallback()) {

    inner class FeatureViewHolder(
        val binding: ItemFeatureBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeatureViewHolder {
        return FeatureViewHolder(
            ItemFeatureBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: FeatureViewHolder, position: Int) {
        val item = getItem(position)
        holder.binding.root.setOnClickListener { onItemClick(item) }
    }

    class DiffCallback : DiffUtil.ItemCallback<FeatureItemUiModel>() {
        override fun areItemsTheSame(
            oldItem: FeatureItemUiModel,
            newItem: FeatureItemUiModel
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: FeatureItemUiModel,
            newItem: FeatureItemUiModel
        ): Boolean {
            return oldItem == newItem
        }
    }
}
```

## Koin Module Form

```kotlin
val featureModule = module {
    single<FeatureRepository> { FeatureRepositoryImpl(get(), get()) }
    factory { ObserveFeatureItemsUseCase(get()) }
    factory { SubmitFeatureItemUseCase(get()) }
    viewModel { FeatureViewModel(get(), get()) }
}
```

Follow the existing module files under `di/` before adding a new module.

## Naming

- Fragment: `FeatureFragment`
- Activity: `FeatureActivity`
- ViewModel: `FeatureViewModel`
- State: `FeatureUiState`
- Effect: `FeatureUiEffect`
- Event/action methods: `onPrimaryClick`, `onItemSelected`, `onRetryClick`
- Use case: `ObserveFeatureUseCase`, `GetFeatureUseCase`, `SaveFeatureUseCase`
- Repository interface: `FeatureRepository`
- Repository implementation: `FeatureRepositoryImpl`
- Data source: `FeatureLocalDataSource`, `FeatureRemoteDataSource`
- Mapper file: `FeatureMappers.kt`

Names should describe product behavior, not implementation details.
