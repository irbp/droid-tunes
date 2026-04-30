---
name: android-data-layer
description: |
  Data layer patterns for Android/KMP - data sources, repositories, DTOs, mappers, Room entities, Ktor HttpClient, safe call helpers, token storage, and offline-first. Use this skill whenever writing or reviewing a data source or repository, creating DTOs or Room entities, writing mappers, setting up the Ktor HttpClient, handling network errors, or implementing token refresh. Trigger on phrases like "create a repository", "create a data source", "add a DAO", "Ktor client", "write a mapper", "DTO", "Room entity", "network call", "token storage", or "offline-first".
---
 
# Android / KMP Data Layer
 
## Error Handling

This skill uses `Result<T, E>`, `DataError`, and the extension helpers defined in the **android-error-handling** skill. Refer to that skill for the full `Result` wrapper, `DataError` sealed interface, and `map`/`onSuccess`/`onFailure`/`asEmptyResult` extensions.

---

## Data Source vs Repository

- **Repository** — the single source of truth exposed to the domain and presentation layers. It always exists, even when there is only one underlying data source. It may contain its own logic (mapping, sorting, validation, aggregation) and is the only abstraction the ViewModel sees.
- **Data source** — a detail of the data layer that accesses a single concrete source (local DB, remote API, file system). Most classes in the data layer are data sources, but their interfaces live inside `data`, not `domain`.

```kotlin
// Domain layer — only the repository interface
interface NoteRepository {
    suspend fun getNotes(): Result<List<Note>, DataError>
    suspend fun addNote(title: String): EmptyResult<DataError>
}

// Data layer — data source interfaces are internal details
interface NoteLocalDataSource {
    suspend fun getNotes(): Result<List<NoteEntity>, DataError.Local>
    suspend fun insertNote(note: NoteEntity): EmptyResult<DataError.Local>
}
```

## Domain Layer Contracts

- Pure Kotlin — no Android/framework imports.
- Contains: domain models, repository **interfaces**, error types.
- **Every repository used by a ViewModel must have an interface in `domain`** — enforces that `presentation` never depends on `data`, and enables testing.

## Data Layer Contracts

- Contains: data source **interfaces** and their implementations, mappers, repositories.
- DTOs live in `feature.<name>.data.remote`.
- Room entities and DAOs live in `feature.<name>.data.local`.
- Data source interfaces are defined here so the repository can depend on abstractions, while still keeping the `data` layer as an internal detail of the application.
- Repository implementations also live here and consume data sources.
 
---
 
## DTOs and Domain Models
 
- Always separate: DTOs (data layer) ↔ Domain Models (domain layer).
- Domain models never go directly into Room entities or Ktor request/response bodies.
- Mappers are simple extension functions living in the data layer alongside the DTO:
 
```kotlin
fun NoteDto.toNote(): Note = Note(id = id, title = title, ...)
fun Note.toNoteDto(): NoteDto = NoteDto(id = id, title = title, ...)
fun NoteEntity.toNote(): Note = ...
fun Note.toNoteEntity(): NoteEntity = ...
```
 
---
 
## Implementations

Name implementations for what makes them unique.
- **Data source**: **never** suffix with `Impl`. The name must describe the concrete source (`Room`, `Ktor`, `Firebase`, etc.).
- **Repository**: if there is only one real implementation, **`Impl` is acceptable** (e.g. `NoteRepositoryImpl`). If multiple real implementations exist, use descriptive names (e.g. `OfflineFirstNoteRepository`, `CacheOnlyNoteRepository`). Fakes in tests keep the `Fake` prefix (`FakeNoteRepository`).

### Data source (single concrete source)

```kotlin
class RoomNoteDataSource(private val dao: NoteDao) : NoteLocalDataSource {
    override suspend fun getNotes(): Result<List<NoteEntity>, DataError.Local> {
        return try {
            Result.Success(dao.getAllNotes())
        } catch (e: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun insertNote(note: NoteEntity): EmptyResult<DataError.Local> {
        return try {
            dao.insert(note)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }
}
```

### Repository (always exists — single or multiple sources)

Even with a single underlying source, the repository may contain its own logic:

```kotlin
class NoteRepositoryImpl(
    private val localDataSource: NoteLocalDataSource
) : NoteRepository {

    override suspend fun getNotes(): Result<List<Note>, DataError> {
        return localDataSource.getNotes()
            .map { entities -> entities.map { it.toNote() } }
            .map { notes -> notes.sortedByDescending { it.createdAt } }
    }

    override suspend fun addNote(title: String): EmptyResult<DataError> {
        if (title.isBlank()) {
            return Result.Error(DataError.Local.VALIDATION_ERROR)
        }

        val note = Note(
            id = generateId(),
            title = title.trim(),
            createdAt = System.currentTimeMillis()
        )

        return localDataSource.insertNote(note.toNoteEntity())
    }
}
```

Repository with multiple sources (offline-first):

```kotlin
class OfflineFirstNoteRepository(
    private val localDataSource: NoteLocalDataSource,
    private val remoteDataSource: NoteRemoteDataSource
) : NoteRepository {
    override suspend fun getNotes(): Result<List<Note>, DataError> {
        return remoteDataSource.fetchNotes()
            .onSuccess { notes -> localDataSource.insertAll(notes) }
            .onFailure { localDataSource.getNotes() }
    }
}
```

Use names like `RoomNoteDataSource`, `KtorNoteDataSource`, `NoteRepositoryImpl`, `OfflineFirstNoteRepository`. The name should tell you what the class wraps or how it behaves.
 
---
 
## Ktor — HttpClient Factory (`core.data`)
 
Configure the client once. Accept the engine externally so tests can swap in a mock engine:
 
```kotlin
object HttpClientFactory {
    fun create(engine: HttpClientEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) { json() }
        install(Auth) {
            bearer {
                loadTokens { /* load from DataStore */ }
                refreshTokens { /* call refresh endpoint, save new tokens */ }
            }
        }
        install(Logging) { logger = Logger.DEFAULT; level = LogLevel.ALL }
        defaultRequest { contentType(ContentType.Application.Json) }
    }
}
```
 
Inject `HttpClient` via Koin. For KMP, use the platform default engine.
 
---
 
## Ktor — Safe Call Helpers (`core.data`)

Use `safeCall` / `responseToResult` helpers and typed extension functions (`HttpClient.get`, `HttpClient.post`, `HttpClient.delete`) to keep data source call sites clean and uniform. See the **android-error-handling** skill for the full implementation of these helpers.

```kotlin
suspend fun getNotes(): Result<List<NoteDto>, DataError.Network> {
    return httpClient.get(route = "/notes")
}
```
 
---
 
## Token Storage
 
Store tokens in DataStore (in `core.data` or a dedicated `core.auth` / `feature.auth.data` package). The Ktor `Auth` plugin reads/writes tokens and handles 401 refresh automatically.
 
---
 
## Room Migrations
 
Prefer `@Database(autoMigrations = [AutoMigration(from = 1, to = 2)])`. Use manual `Migration` objects when the schema change is too complex for auto-migration.
 
---
 
## Offline-First (when applicable)
 
Follow **Room as single source of truth**: fetch from network → persist to Room → expose DB `Flow` to the ViewModel. The ViewModel never observes network responses directly.
 
This pattern is optional — apply it when the project requires offline support.
 
---
 
## Naming Conventions
  
| Thing | Convention | Example |
|---|---|---|
| Data source interface | `<Entity><Local/Remote>DataSource` | `NoteLocalDataSource`, `NoteRemoteDataSource` |
| Data source impl | describe what makes it unique | `RoomNoteDataSource`, `KtorNoteDataSource` |
| Repository interface | `<Entity>Repository` | `NoteRepository` |
| Repository impl | `Impl` when single real implementation; descriptive name when multiple exist | `NoteRepositoryImpl`, `OfflineFirstNoteRepository` |
| DTO | `<Model>Dto` | `NoteDto` |
| Room entity | `<Model>Entity` | `NoteEntity` |
| Mapper | extension fun on source type | `fun NoteDto.toNote()` |
 
---
 
## Checklist: Adding a New Data Source or Repository

- [ ] Define domain model(s) in `feature.<name>.domain`
- [ ] Define **repository interface** in `feature.<name>.domain`
- [ ] Define feature-specific error type(s) in `feature.<name>.domain` (implement `Error`) — see **android-error-handling** skill
- [ ] Define DTOs in `feature.<name>.data.remote`, Room entities and DAOs in `feature.<name>.data.local`
- [ ] Write mappers as extension functions in `feature.<name>.data`
- [ ] Define **data source interface(s)** in `feature.<name>.data`
- [ ] Implement data source(s) in `feature.<name>.data`, named for what makes it unique
- [ ] Implement **repository** in `feature.<name>.data`, named for what makes it unique
 