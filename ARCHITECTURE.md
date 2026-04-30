# DroidTunes — Architecture

This document describes the architecture of **DroidTunes**, an Android music player app that consumes the Apple iTunes Search API. It is written for both engineers and AI agents who need to understand, extend, or maintain the codebase.

> **Principles at a glance**
> - Single Gradle module (`:app`) with feature-first packages.
> - Clean Architecture: `Presentation` → `Domain` ← `Data`.
> - Room is the single source of truth for offline-first features.
> - MVI in the presentation layer: `State` + `Action` + `Event`.
> - Cross-feature navigation via callback lambdas — never direct route imports.
> - Fakes over mocks in unit tests.
> - Typed errors everywhere via `Result<T, E>`.

---

## Table of Contents

1. [Tech Stack](#tech-stack)
2. [High-Level Architecture](#high-level-architecture)
3. [Package Structure](#package-structure)
4. [Feature Deep Dive: `songs`](#feature-deep-dive-songs)
5. [Presentation Layer (MVI)](#presentation-layer-mvi)
6. [Domain Layer](#domain-layer)
7. [Data Layer](#data-layer)
8. [Cross-Feature Communication](#cross-feature-communication)
9. [Dependency Injection](#dependency-injection)
10. [Navigation](#navigation)
11. [Error Handling](#error-handling)
12. [Testing Strategy](#testing-strategy)
13. [Quality Gates](#quality-gates)

---

## Tech Stack

| Concern | Library |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Navigation | Compose Navigation (type-safe, KotlinX Serialization) |
| Architecture | MVVM / MVI |
| Async | Kotlin Coroutines + Flow |
| DI | Koin |
| Networking | Ktor Client |
| Local DB | Room |
| Image loading | Coil |
| Audio playback | ExoPlayer (Media3) |
| Testing | JUnit4, Turbine, AssertK, kotlinx-coroutines-test |
| Pagination | Manual (offset / limit via ViewModel state) |
| Static analysis | ktlint + Detekt (with `detekt-compose`) |
| Architecture tests | Konsist |

---

## High-Level Architecture

The project follows **Clean Architecture** inside a **single Gradle module**. Code is organized by **feature first**, then by **layer** inside each feature.

```mermaid
graph TB
    subgraph ":app"
        subgraph core["core.* (shared)"]
            CD[core.domain]
            CP[core.presentation]
        end

        subgraph infra["Infrastructure"]
            NW[network<br/>HttpClientFactory, Ktor]
            DB[(database<br/>AppDatabase)]
            CA[cache<br/>MediaCache]
        end

        subgraph feature["feature.*"]
            direction TB
            subgraph songs["feature.songs"]
                SP[songs.presentation]
                SD[songs.domain]
                SData[songs.data]
            end

            subgraph album["feature.album"]
                AP[album.presentation]
                AD[album.domain]
                AData[album.data]
            end

            subgraph player["feature.player"]
                PP[player.presentation]
                PD[player.domain]
                PData[player.data]
            end
        end

        subgraph wiring[":app wiring"]
            NavHost[NavHost]
            Koin[startKoin]
        end
    end

    SP --> SD
    SData --> SD
    AP --> AD
    AData --> AD
    PP --> PD
    PData --> PD

    SD --> CD
    AD --> CD
    PD --> CD

    SP --> CP
    AP --> CP
    PP --> CP

    PD -.->|uses domain| SD

    SData --> NW
    AData --> NW
    PData --> NW

    SData --> DB
    AData --> DB
    PData --> DB

    PData --> CA

    NavHost --> SP
    NavHost --> AP
    NavHost --> PP

    Koin --> songs
    Koin --> album
    Koin --> player
```

### Dependency Rules

| Layer | May depend on |
|---|---|
| `presentation` | `domain` (own feature), `domain` (other features), `core.domain`, `core.presentation`, `ui.component`, `ui.theme` |
| `data` | `domain` (own feature), `core.domain`, `core.data`, `core.database` |
| `domain` | `core.domain` and `domain` (other features) — **never** `data` or `presentation` |
| `:app` / DI | everything (wires all packages) |

### Golden Rules

1. **No cross-feature dependencies in `data` or `presentation`.** The `domain` layer may be shared across features. If `data` or `presentation` code is needed by two or more features, move it to the appropriate `core.*` package.
2. **State lives in the ViewModel** (`StateFlow`). Never use `remember` / `rememberSaveable` for application state.
3. **Inject ViewModels only in `Root` composables** using `koinViewModel()`. Never pass them down the tree.
4. **Navigation without ViewModel logic** (e.g. tapping a list item) should be handled directly in the UI, not via a ViewModel `Event`.
5. **Separate DTOs, Domain Models, and UI Models.** Use extension-function mappers in the data layer.
6. **Never throw exceptions for expected failures.** Catch and convert to `Result.Error` at the responsible layer.
7. **Room is the single source of truth** for offline-first features. Expose DB `Flow`s to the ViewModel.
8. **Data source interfaces** must live in `data` so the API implementation can be swapped without affecting other layers.
9. **Prefer fakes over mocks** in unit tests.
10. **Map every user-facing error** to `UiText` via `.toUiText()` extension functions.

---

## Package Structure

```
dev.italopaulino.droidtunes/
├── core/
│   ├── domain/              ← Shared domain models, Result wrapper, DataError, pagination
│   ├── presentation/        ← UiText, ObserveAsEvents, error-to-string mappers
│   └── data/                ← (network helpers live under network/ instead)
├── database/                ← AppDatabase, DatabaseModule
├── network/                 ← NetworkClient interface, Ktor implementation, HttpClientFactory
├── cache/                   ← MediaCache module
├── feature/
│   ├── songs/
│   │   ├── domain/          ← Song, SongRepository, UseCases, SongsError
│   │   ├── data/            ← DTOs, Entities, DAOs, Mappers, DataSources, Repository impl
│   │   ├── presentation/    ← SongsViewModel, SongsState/Action/Event, SongsScreen
│   │   ├── navigation/      ← SongsRoute, SongsGraph
│   │   └── di/              ← songsFeatureModule
│   ├── album/
│   │   └── ...
│   └── player/
│       └── ...
├── ui/
│   ├── component/           ← Shared composables (PlaceholderMessage, MoreOptionsBottomSheet, AlbumArtwork)
│   └── theme/               ← DroidTunesTheme, colors, typography
├── di/
│   └── AppModule.kt         ← Aggregates all modules
└── App.kt                   ← KoinApplication + NavHost wiring
```

> **Note on "modules"**: The term "module" refers to a logical unit of organization (a package), not a Gradle module. Visibility boundaries between features are enforced by convention and code review.

### Room Database Distribution

- **Per-feature**: Room Entities and DAOs live inside `feature.<name>.data`.
- **Centralized**: The `@Database` class, provider, and migrations live in `database`.
- Features access the database by importing `database` and using their own DAOs/entities.

---

## Feature Deep Dive: `songs`

The `songs` feature is the richest example of the project's architecture. It demonstrates:

- **Offline-first cache** with Room
- **Manual pagination** (offset / limit)
- **Pull-to-refresh**
- **Cross-feature domain dependency** (player uses `MarkSongAsPlayedUseCase`)
- **Full MVI cycle** (State, Action, Event, ViewModel)
- **Navigation** via callbacks
- **Search with debounce**
- **Recently played** section backed by local DB

### Component Diagram

```mermaid
graph LR
    subgraph Presentation
        SR[SongsRoot<br/>koinViewModel]
        SS[SongsScreen<br/>state + onAction]
        VM[SongsViewModel<br/>StateFlow + Channel]
    end

    subgraph Domain
        UC1[SearchSongsUseCase<br/>validation + pagination]
        UC2[GetRecentlyPlayedUseCase]
        UC3[MarkSongAsPlayedUseCase]
        RI[SongRepository<br/>interface]
    end

    subgraph Data
        Repo[OfflineFirstSongRepository]
        RDS[KtorSongRemoteDataSource]
        LDS[RoomSongLocalDataSource]
        DTO[SongDto / SearchResponseDto]
        ENT[SongEntity / SongQueryEntity]
        DAO[SongDao / SongQueryDao]
    end

    subgraph External
        API[iTunes Search API]
        DB[(Room Database)]
    end

    SR --> VM
    SS --> SR
    VM --> UC1
    VM --> UC2
    UC1 --> RI
    UC2 --> RI
    UC3 --> RI
    RI --> Repo
    Repo --> RDS
    Repo --> LDS
    RDS --> DTO
    LDS --> DAO
    DAO --> ENT
    RDS --> API
    DAO --> DB
```

### End-to-End Data Flow

```mermaid
sequenceDiagram
    actor User
    participant UI as SongsScreen
    participant Root as SongsRoot
    participant VM as SongsViewModel
    participant UC as SearchSongsUseCase
    participant Repo as OfflineFirstSongRepository
    participant Remote as KtorSongRemoteDataSource
    participant Local as RoomSongLocalDataSource
    participant API as iTunes API
    participant DB as Room DB

    User->>UI: Types query
    UI->>Root: onAction(OnQueryChange)
    Root->>VM: onAction(OnQueryChange)
    VM->>VM: Debounce 300ms
    VM->>UC: invoke(query, offset=0)
    UC->>UC: Validate input
    UC->>UC: Calculate apiLimit
    UC->>Repo: searchSongs(query, apiLimit)
    Repo->>Remote: searchSongs(query, apiLimit)
    Remote->>API: GET /search?term=...
    API-->>Remote: JSON response
    Remote-->>Repo: Result.Success(PaginatedData<SongDto>)
    Repo->>Repo: onSuccess { save to local }
    Repo->>Local: saveSongs(query, entities)
    Local->>DB: INSERT songs + query mapping
    Repo-->>UC: Result.Success(PaginatedData<Song>)
    UC->>UC: Drop + take for page window
    UC->>UC: hasMorePages = logic
    UC-->>VM: Result.Success(PaginatedResult<Song>)
    VM->>VM: _state.update { copy(songs=..., isLoading=false) }
    VM-->>Root: StateFlow emission
    Root-->>UI: Recompose with new state
    UI-->>User: Display song list

    alt Network failure
        Remote-->>Repo: Result.Error(DataError.Network.*)
        Repo->>Local: getSongs(query)
        Local->>DB: SELECT cached songs
        DB-->>Local: cached entities
        Local-->>Repo: Flow<List<SongEntity>>
        Repo->>Repo: Map to domain
        Repo-->>UC: Result.Success(fallback cached)
    end
```

---

## Presentation Layer (MVI)

Every screen follows a strict MVI pattern:

1. **State** — a single `data class` holding all UI state fields.
2. **Action** — a `sealed interface` of all user-triggered actions.
3. **Event** — a `sealed interface` of one-time side effects (snackbar, permission request).
4. **ViewModel** — holds `StateFlow<State>`, processes `Action`, emits `Event` via `Channel`.

### State

```kotlin
// feature.songs.presentation.SongsState
data class SongsState(
    val query: String = "",
    val isSearchActive: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isLoadingRecent: Boolean = true,
    val songs: List<Song> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val hasMorePages: Boolean = false,
    val error: UiText? = null,
    val isEmptyState: Boolean = false,
    val isNetworkErrorPlaceholder: Boolean = false,
    val selectedSong: Song? = null,
)
```

Always update state with `.update { }` — never replace the entire flow:

```kotlin
_state.update { it.copy(isLoading = true) }
```

### Action (Intent)

```kotlin
// feature.songs.presentation.SongsAction
sealed interface SongsAction {
    data object OnSearchIconClick : SongsAction
    data class OnQueryChange(val query: String) : SongsAction
    data object OnClearQueryClick : SongsAction
    data object OnLoadMore : SongsAction
    data object OnRefresh : SongsAction
    data class OnMoreOptionsClick(val song: Song) : SongsAction
    data object OnDismissBottomSheet : SongsAction
}
```

### Event (one-time side effects)

```kotlin
// feature.songs.presentation.SongsEvent
sealed interface SongsEvent {
    data class ShowSnackbar(val message: UiText) : SongsEvent
}
```

### ViewModel

```kotlin
// feature.songs.presentation.SongsViewModel
class SongsViewModel(
    private val searchSongsUseCase: SearchSongsUseCase,
    private val getRecentlyPlayedUseCase: GetRecentlyPlayedUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow(SongsState())
    val state: StateFlow<SongsState> = _state.asStateFlow()

    private val _events = Channel<SongsEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: SongsAction) {
        when (action) {
            SongsAction.OnSearchIconClick -> activateSearch()
            is SongsAction.OnQueryChange -> handleQueryChange(action.query)
            SongsAction.OnClearQueryClick -> clearSearch()
            SongsAction.OnLoadMore -> loadMore()
            SongsAction.OnRefresh -> refresh()
            is SongsAction.OnMoreOptionsClick -> showMoreOptions(action.song)
            SongsAction.OnDismissBottomSheet -> dismissBottomSheet()
        }
    }

    private fun handleQueryChange(query: String) {
        _state.update { it.copy(query = query, isEmptyState = false, error = null) }
        searchJob?.cancel()
        if (query.isBlank()) {
            clearResults()
        } else {
            searchJob = viewModelScope.launch {
                delay(300L)
                search(offset = 0, query = query.trim())
            }
        }
    }

    private suspend fun search(offset: Int, query: String) {
        setLoading(offset)
        searchSongsUseCase(query = query, offset = offset)
            .onSuccess { handleSearchSuccess(it, offset) }
            .onFailure { /* emit event or update placeholder state */ }
    }
}
```

### Composable Structure

Both `Root` and `Screen` live in the **same file**.

- **Root** (`SongsRoot`): Injects ViewModel, observes events, passes state + `onAction` down.
- **Screen** (`SongsScreen`): Receives only `state` and `onAction`. No ViewModel reference. Can be previewed independently.

```kotlin
// feature.songs.presentation.SongsScreen.kt

@Composable
fun SongsRoot(
    onNavigateToPlayer: (Song) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
    viewModel: SongsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SongsEvent.ShowSnackbar -> { /* show snackbar */ }
        }
    }

    SongsScreen(
        state = state,
        onAction = viewModel::onAction,
        onSongClick = onNavigateToPlayer,
        onMoreOptionsClick = { viewModel.onAction(SongsAction.OnMoreOptionsClick(it)) },
        onNavigateToAlbum = onNavigateToAlbum,
    )
}

@Composable
fun SongsScreen(
    state: SongsState,
    snackbarHostState: SnackbarHostState,
    onAction: (SongsAction) -> Unit,
    onSongClick: (Song) -> Unit,
    onMoreOptionsClick: (Song) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Pure UI: renders state and forwards actions
}
```

### Process Death

When a screen involves critical user input, restore essential fields using `SavedStateHandle`:

```kotlin
class NoteEditorViewModel(
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(
        NoteEditorState(title = savedStateHandle["title"] ?: "")
    )

    fun onAction(action: NoteEditorAction) {
        when (action) {
            is NoteEditorAction.OnTitleChange -> {
                savedStateHandle["title"] = action.title
                _state.update { it.copy(title = action.title) }
            }
        }
    }
}
```

---

## Domain Layer

The domain layer is **pure Kotlin** — no Android or framework imports.

### What lives here

- Domain models
- Repository **interfaces**
- Use cases
- Feature-specific error types

### Domain Model

```kotlin
// feature.songs.domain.model.Song
data class Song(
    val trackId: Long,
    val trackName: String,
    val artistName: String,
    val collectionName: String,
    val collectionId: Long,
    val artworkUrlSmall: String,
    val artworkUrlLarge: String,
    val previewUrl: String,
    val trackTimeMillis: Long,
    val trackNumber: Int,
)
```

### Repository Interface

Every repository used by a ViewModel must have an interface in `domain`. This enforces that `presentation` never depends on `data`, and enables testing with fakes.

```kotlin
// feature.songs.domain.repository.SongRepository
interface SongRepository {
    suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError>

    fun getRecentlyPlayed(): Flow<List<Song>>

    fun getSongByTrackId(trackId: Long): Flow<Song?>

    suspend fun markSongAsPlayed(trackId: Long): EmptyResult<DataError>
}
```

### UseCase

Use cases encapsulate business rules and are pure Kotlin.

```kotlin
// feature.songs.domain.usecase.SearchSongsUseCase
class SearchSongsUseCase(
    private val songRepository: SongRepository,
) {
    suspend operator fun invoke(
        query: String,
        offset: Int,
        limit: Int = DEFAULT_LIMIT,
    ): Result<PaginatedResult<Song>, Error> {
        val validationError = validateInput(query, offset, limit)
        if (validationError != null) {
            return Result.Error(validationError)
        }

        val apiLimit = Paginator.calculateApiLimit(offset, limit, MAX_API_LIMIT)

        return songRepository
            .searchSongs(query.trim(), apiLimit)
            .map { data ->
                val items = data.items.drop(offset).take(limit)
                val hasMorePages =
                    data.items.size == apiLimit && (offset + items.size < MAX_API_LIMIT)
                PaginatedResult(items = items, hasMorePages = hasMorePages)
            }
    }

    private fun validateInput(query: String, offset: Int, limit: Int): SongsError? =
        when {
            query.isBlank() -> SongsError.EMPTY_QUERY
            offset < 0 || limit <= 0 -> SongsError.INVALID_PAGINATION
            else -> null
        }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MAX_API_LIMIT = 200
    }
}
```

---

## Data Layer

The data layer owns everything related to data access and persistence.

### Data Source vs Repository

- **Repository** — the single source of truth exposed to the domain and presentation layers. It always exists, even when there is only one underlying data source. It may contain its own logic (mapping, sorting, validation, aggregation).
- **Data source** — a detail of the data layer that accesses a single concrete source (local DB, remote API, file system). Most classes in the data layer are data sources, but their interfaces live inside `data`, not `domain`.

### DTOs and Domain Models

Always separate: DTOs (data layer) ↔ Domain Models (domain layer). Domain models never go directly into Room entities or Ktor request/response bodies.

```kotlin
// feature.songs.data.remote.SongDto
@Serializable
data class SongDto(
    @SerialName("trackId") val trackId: Long,
    @SerialName("trackName") val trackName: String,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("collectionName") val collectionName: String? = null,
    @SerialName("collectionId") val collectionId: Long? = null,
    @SerialName("artworkUrl100") val artworkUrlSmall: String? = null,
    @SerialName("previewUrl") val previewUrl: String? = null,
    @SerialName("trackTimeMillis") val trackTimeMillis: Long? = null,
    @SerialName("trackNumber") val trackNumber: Int? = null,
)
```

### Mappers

Mappers are simple extension functions living in the data layer alongside the DTO/Entity:

```kotlin
// feature.songs.data.mapper.SongMappers

fun SongDto.toSong(): Song {
    val artworkSmall = artworkUrlSmall.orEmpty()
    return Song(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName.orEmpty(),
        collectionName = collectionName.orEmpty(),
        collectionId = collectionId ?: 0L,
        artworkUrlSmall = artworkSmall,
        artworkUrlLarge = artworkSmall.replace("100x100", "600x600"),
        previewUrl = previewUrl.orEmpty(),
        trackTimeMillis = trackTimeMillis ?: 0L,
        trackNumber = trackNumber ?: 0,
    )
}

fun SongEntity.toSong(): Song = /* ... */

fun Song.toEntity(lastPlayedAt: Long? = null): SongEntity = /* ... */
```

### Data Source Implementations

Name implementations for what makes them unique. **Never** suffix data sources with `Impl`.

```kotlin
// feature.songs.data.remote.KtorSongRemoteDataSource
class KtorSongRemoteDataSource(
    private val networkClient: NetworkClient,
) : SongRemoteDataSource {
    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<SongDto>, DataError.Network> =
        networkClient
            .get<SearchResponseDto>(
                route = "/search",
                queryParameters = mapOf(
                    "term" to query,
                    "media" to "music",
                    "limit" to limit,
                    "entity" to "song",
                ),
            ).map { PaginatedData(it.results, it.resultCount) }
}
```

```kotlin
// feature.songs.data.local.RoomSongLocalDataSource
class RoomSongLocalDataSource(
    private val songDao: SongDao,
    private val songQueryDao: SongQueryDao,
) : SongLocalDataSource {
    override fun getSongs(query: String): Flow<List<SongEntity>> =
        songDao.getSongsByQuery(query)

    override fun getRecentlyPlayed(): Flow<List<SongEntity>> =
        songDao.getRecentlyPlayed()

    override suspend fun saveSongs(
        query: String?,
        songs: List<SongEntity>,
    ): EmptyResult<DataError.Local> = try {
        // Merge with existing lastPlayedAt timestamps
        val existing = songDao
            .getSongsByTrackIds(songs.map { it.trackId })
            .associate { it.trackId to it.lastPlayedAt }
        val merged = songs.map { it.copy(lastPlayedAt = existing[it.trackId] ?: it.lastPlayedAt) }
        songDao.insertAll(merged)
        query?.let {
            songQueryDao.insertAll(songs.map { SongQueryEntity(it.trackId, it) })
        }
        Result.Success(Unit)
    } catch (e: SQLiteException) {
        Result.Error(DataError.Local.UNKNOWN)
    }
}
```

### Repository (Offline-First)

Even with a single underlying source, the repository may contain its own logic. With multiple sources, it orchestrates them.

```kotlin
// feature.songs.data.repository.OfflineFirstSongRepository
class OfflineFirstSongRepository(
    private val remoteDataSource: SongRemoteDataSource,
    private val localDataSource: SongLocalDataSource,
) : SongRepository {
    override suspend fun searchSongs(
        query: String,
        limit: Int,
    ): Result<PaginatedData<Song>, DataError> {
        val remoteResult = remoteDataSource.searchSongs(query, limit)

        remoteResult.onSuccess { data ->
            localDataSource.saveSongs(
                query = query,
                songs = data.items.map { it.toSong().toEntity() },
            )
        }

        val mapped = remoteResult.map { data ->
            PaginatedData(
                items = data.items.map { it.toSong() },
                totalAvailable = data.totalAvailable,
            )
        }
        return fallbackToLocal(mapped, query)
    }

    private suspend fun fallbackToLocal(
        result: Result<PaginatedData<Song>, DataError>,
        query: String,
    ): Result<PaginatedData<Song>, DataError> {
        if (result !is Result.Error) return result
        val cached = localDataSource.getSongs(query).firstOrNull()
        return if (!cached.isNullOrEmpty()) {
            Result.Success(
                PaginatedData(
                    items = cached.map { it.toSong() },
                    totalAvailable = cached.size,
                ),
            )
        } else {
            result
        }
    }
}
```

### Offline-First Pattern

1. Fetch from network.
2. Persist to Room.
3. Expose DB `Flow` to the ViewModel.

The ViewModel **never** observes network responses directly. Room is the single source of truth.

---

## Cross-Feature Communication

### Domain sharing

Features may depend on the `domain` layer of other features. `data` and `presentation` layers must remain isolated.

```kotlin
// feature.player.di.playerFeatureModule
val playerFeatureModule = module {
    single<AudioPlayer> { Media3AudioPlayer(androidContext()) }
    factoryOf(::GetPlayerPlaylistUseCase)
    factoryOf(::MarkSongAsPlayedUseCase)  // Lives in feature.songs.domain!
    viewModelOf(::PlayerViewModel)
}
```

### Navigation without coupling

Cross-feature navigation happens via **callback lambdas**, never by importing routes from other features.

```kotlin
// App.kt — NavHost wiring
NavHost(navController = navController, startDestination = SongsGraphRoute) {
    songsGraph(
        onNavigateToPlayer = { collectionId, trackId ->
            navController.navigate(PlayerRoute(collectionId, trackId))
        },
        onNavigateToAlbum = { collectionId ->
            navController.navigate(AlbumRoute(collectionId))
        },
    )
    albumGraph(
        onNavigateBack = { navController.popBackStack() },
        onNavigateToPlayer = { collectionId, trackId ->
            navController.navigate(PlayerRoute(collectionId, trackId))
        },
    )
    playerGraph(
        onNavigateBack = { navController.popBackStack() },
        onNavigateToAlbum = { collectionId ->
            navController.navigate(AlbumRoute(collectionId))
        },
    )
}
```

```mermaid
graph LR
    subgraph Songs
        SG[SongsGraph]
    end
    subgraph Album
        AG[AlbumGraph]
    end
    subgraph Player
        PG[PlayerGraph]
    end
    subgraph App
        NH[NavHost]
    end

    NH -->|callback| SG
    NH -->|callback| AG
    NH -->|callback| PG

    SG -.->|callback| NH
    AG -.->|callback| NH
    PG -.->|callback| NH

    style NH fill:#e1f5e1
```

> `SongsGraph` never imports `PlayerRoute` or `AlbumRoute`. It only exposes lambdas (`onNavigateToPlayer`, `onNavigateToAlbum`) that `:app` wires to the real destinations.

---

## Dependency Injection

We use **Koin**. Each feature declares **exactly one** Koin module in its `di` package, aggregating all data and presentation dependencies.

### Feature Module

```kotlin
// feature.songs.di.songsFeatureModule
val songsFeatureModule = module {
    single<SongDao> { get<AppDatabase>().songDao() }
    single<SongQueryDao> { get<AppDatabase>().songQueryDao() }
    singleOf(::KtorSongRemoteDataSource) bind SongRemoteDataSource::class
    singleOf(::RoomSongLocalDataSource) bind SongLocalDataSource::class
    singleOf(::OfflineFirstSongRepository) bind SongRepository::class
    factoryOf(::SearchSongsUseCase)
    factoryOf(::GetRecentlyPlayedUseCase)
    viewModelOf(::SongsViewModel)
}
```

### Assembly in `:app`

```kotlin
// di.AppModule.kt
val appModule = listOf(
    cacheModule,
    networkModule,
    databaseModule,
    songsFeatureModule,
    albumFeatureModule,
    playerFeatureModule,
)
```

```kotlin
// App.kt
KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
    DroidTunesTheme { /* NavHost */ }
}
```

### Scoping Rules

| Scope | Preferred form | Fallback form | When to use |
|---|---|---|---|
| Singleton | `singleOf(::Impl) { bind<Interface>() }` | `single { ... }` | One instance for the app lifetime (repositories, HttpClient, DB) |
| ViewModel | `viewModelOf(::MyViewModel)` | `viewModel { ... }` | ViewModel instances scoped to their lifecycle |
| Factory | `factoryOf(::Impl)` | `factory { ... }` | New instance on every injection (UseCases) |

Use the `*Of` constructor-reference form by default. Only use the lambda form when you cannot express the binding with a constructor reference.

---

## Navigation

### Route Objects

Define routes as `@Serializable` objects or data classes in the feature's `navigation` package:

```kotlin
// feature.songs.navigation.SongsRoute
@Serializable data object SongsGraphRoute
@Serializable data object SongsRoute
```

```kotlin
// feature.album.navigation.AlbumRoute
@Serializable data class AlbumRoute(val collectionId: Long)
```

```kotlin
// feature.player.navigation.PlayerRoute
@Serializable data class PlayerRoute(val collectionId: Long, val trackId: Long)
```

### Feature Nav Graph

Each feature exposes a `NavGraphBuilder` extension function:

```kotlin
// feature.songs.navigation.SongsGraph
fun NavGraphBuilder.songsGraph(
    onNavigateToPlayer: (Long, Long) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
) {
    navigation<SongsGraphRoute>(startDestination = SongsRoute) {
        composable<SongsRoute> {
            SongsRoot(
                onNavigateToPlayer = { song ->
                    onNavigateToPlayer(song.collectionId, song.trackId)
                },
                onNavigateToAlbum = onNavigateToAlbum,
            )
        }
    }
}
```

### Passing Arguments

Avoid passing complex objects via navigation — pass IDs and load data in the destination ViewModel.

```kotlin
// Receiving arguments in PlayerViewModel
class PlayerViewModel(
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val collectionId = checkNotNull(savedStateHandle.get<Long>("collectionId"))
    private val trackId = checkNotNull(savedStateHandle.get<Long>("trackId"))
}
```

---

## Error Handling

### Result Wrapper

A generic, typed `Result` that works across all layers:

```kotlin
// core.domain.Result
sealed interface Result<out D, out E : Error> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Error<out E : Error>(val error: E) : Result<Nothing, E>
}

typealias EmptyResult<E> = Result<Unit, E>
```

### Extension Helpers

```kotlin
inline fun <T, E : Error, R> Result<T, E>.map(map: (T) -> R): Result<R, E>
inline fun <T, E : Error> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E>
inline fun <T, E : Error> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E>
fun <T, E : Error> Result<T, E>.asEmptyResult(): EmptyResult<E>
```

### Shared Error Types

```kotlin
// core.domain.DataError
sealed interface DataError : Error {
    enum class Network : DataError {
        BAD_REQUEST, REQUEST_TIMEOUT, UNAUTHORIZED, FORBIDDEN,
        NOT_FOUND, CONFLICT, TOO_MANY_REQUESTS, NO_INTERNET,
        PAYLOAD_TOO_LARGE, SERVER_ERROR, SERVICE_UNAVAILABLE,
        SERIALIZATION, UNKNOWN,
    }

    enum class Local : DataError {
        DISK_FULL, NOT_FOUND, UNKNOWN,
    }
}
```

### Feature-Specific Errors

```kotlin
// feature.songs.domain.SongsError
enum class SongsError : Error {
    EMPTY_QUERY,
    INVALID_PAGINATION,
}
```

### Exception Handling Philosophy

Never throw exceptions for expected failures — always return `Result.Error`:

| Exception origin | Catch in | Example |
|---|---|---|
| HTTP / network | Data layer | `UnresolvedAddressException` → `DataError.Network.NO_INTERNET` |
| Database / disk | Data layer | `SQLiteFullException` → `DataError.Local.DISK_FULL` |
| Business logic | Domain layer | Invalid input → `Result.Error(SongsError.EMPTY_QUERY)` |
| Presentation | Presentation layer | Catch and map to `Result.Error` at that layer |

### Mapping Errors to UiText

Every error type that is displayed to the user should have a `.toUiText()` extension function.

```kotlin
// core.presentation.ErrorMapping
fun DataError.toUiText(): UiText {
    return when (this) {
        DataError.Network.NO_INTERNET -> UiText.StringResource(R.string.error_no_internet)
        DataError.Network.SERVER_ERROR -> UiText.StringResource(R.string.error_server)
        DataError.Local.DISK_FULL -> UiText.StringResource(R.string.error_disk_full)
        else -> UiText.StringResource(R.string.error_unknown)
    }
}
```

---

## Testing Strategy

We use **JUnit4**, **Turbine** for Flow testing, **AssertK** for assertions, and **fakes** over mocks.

### ViewModel Unit Tests

```kotlin
class SongsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(testDispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `loading songs emits notes in state`() = runTest {
        val repo = FakeSongRepository()
        val viewModel = SongsViewModel(repo, FakeGetRecentlyPlayedUseCase())

        viewModel.state.test {
            viewModel.onAction(SongsAction.OnQueryChange("Prince"))
            assertThat(awaitItem().isLoading).isTrue()
            assertThat(awaitItem().songs).isNotEmpty()
        }
    }
}
```

### Repository Tests

Test repositories with fake data sources to verify caching, aggregation, and error-handling logic.

```kotlin
class OfflineFirstSongRepositoryTest {
    private val local = FakeSongLocalDataSource()
    private val remote = FakeSongRemoteDataSource()
    private val repository = OfflineFirstSongRepository(local, remote)

    @Test
    fun `remote error falls back to local stale data`() = runTest {
        local.insert(SongEntity(/* stale data */))
        remote.shouldReturnError = true

        val result = repository.searchSongs("query", 20)

        assertThat(result.isSuccess).isTrue()
    }
}
```

### Architecture Tests (Konsist)

We enforce architecture rules automatically using **Konsist**:

- `ArchitectureLayeringTest` — domain does not depend on data/presentation/network
- `FeatureIndependenceTest` — no cross-feature data/presentation imports
- `DomainPurityTest` — domain has no Android, Compose, Ktor, or Room imports
- `MviPatternTest` — State is data class, Action/Event are sealed interfaces, Screen composables don't take ViewModels
- `NamingConventionTest` — ViewModels end with `ViewModel`, data sources don't end with `Impl`, etc.
- `KoinDiRulesTest` — Screen composables don't call `koinViewModel()`, Root composables do

Example:

```kotlin
class ArchitectureLayeringTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `domain classes should not depend on data layer`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import -> import.name.contains(".data.") }
            }
    }
}
```

---

## Quality Gates

The project uses **ktlint** and **Detekt** to enforce code style and static analysis. Both run automatically via **lefthook** on every `pre-commit`.

### ktlint

- **Check**: `./gradlew ktlintCheck`
- **Auto-format**: `./gradlew ktlintFormat`
- Config overrides in `.editorconfig`

### Detekt

- **Check**: `./gradlew detekt`
- Report: `app/build/reports/detekt/detekt.html`
- `detekt-compose` ruleset enabled (`ModifierMissing`, `ComposeNaming`, `ComposeRememberMissing`, etc.)
- Clean Code thresholds enforced (`LongMethod` max 30 lines, `CyclomaticComplexMethod` max 10)
- Composables and tests are exempt from certain rules
- `ignoreFailures = false` — any violation fails the build

### Task Completion Checklist

Whenever you finish implementing a task, always run:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest
```

This runs formatting verification, static analysis, and unit tests. Never skip this step.

---

## Summary

DroidTunes is built on a small set of strict rules that keep the codebase predictable:

1. **Feature-first, then layer.** Every feature has `domain`, `data`, and `presentation`.
2. **Domain is pure Kotlin** and knows nothing about Android, Compose, or networking.
3. **Presentation is dumb.** Composables render state and forward actions. All logic lives in the ViewModel.
4. **Room is the source of truth.** Network fetches persist to Room; the UI observes Room `Flow`s.
5. **Errors are typed.** `Result<T, E>` flows from the data layer up to the UI, where they become `UiText`.
6. **Features don't couple.** Cross-feature communication goes through shared `domain` and callback lambdas in `:app`.
7. **Tests enforce the rules.** Konsist architecture tests guarantee that the dependency graph stays clean over time.

If you need to add a new feature, create `feature.<name>.domain`, `feature.<name>.data`, and `feature.<name>.presentation`, define a single Koin module in `feature.<name>.di`, expose a nav graph in `feature.<name>.navigation`, and wire both in `:app`.
