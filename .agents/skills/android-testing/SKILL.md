---
name: android-testing
description: |
  Testing patterns for Android/KMP - ViewModel unit tests with JUnit5, Turbine, AssertK, UnconfinedTestDispatcher, fake repositories, SavedStateHandle, and Compose UI tests. Use this skill whenever writing or reviewing tests for ViewModels, repositories, use cases, or Compose screens. Trigger on phrases like "write a test", "unit test the ViewModel", "test a repository", "Turbine", "fake repository", "UnconfinedTestDispatcher", "runTest", "ComposeTestRule", or "JUnit5".
---
 
# Android / KMP Testing
 
## Stack
 
| Concern | Library |
|---|---|
| Test framework | JUnit5 |
| Assertions | AssertK |
| Flow / StateFlow testing | Turbine |
| Coroutine testing | `kotlinx-coroutines-test` + `UnconfinedTestDispatcher` |
| UI testing | `ComposeTestRule` |
| Screenshot testing | Paparazzi |
 
---
 
## ViewModel Unit Tests
 
### Setup
 
```kotlin
class NoteListViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
 
    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }
 
    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }
}
```
 
### Testing State with Turbine
 
```kotlin
@Test
fun `loading notes emits notes in state`() = runTest {
    val repo = FakeNoteRepository()
    val viewModel = NoteListViewModel(repo)
 
    viewModel.state.test {
        viewModel.onAction(NoteListAction.OnRefreshClick)
        assertThat(awaitItem().isLoading).isTrue()
        assertThat(awaitItem().notes).isNotEmpty()
    }
}
```
 
### Testing Events (one-time side effects)

Events are for side effects that the ViewModel must process first (e.g., showing a snackbar after an operation). Navigation that doesn't require ViewModel processing should be handled directly by the UI — see the **android-presentation-mvi** skill.

```kotlin
@Test
fun `deleting note shows success snackbar`() = runTest {
    val viewModel = NoteListViewModel(FakeNoteRepository())

    viewModel.events.test {
        viewModel.onAction(NoteListAction.OnDeleteNote("123"))
        assertThat(awaitItem()).isEqualTo(
            NoteListEvent.ShowSnackbar(UiText.StringResource(R.string.note_deleted))
        )
    }
}
```

---

## UseCase / Interactor Tests

UseCases encapsulate business rules and are pure Kotlin (no Android framework). Test them directly with fakes.

```kotlin
class GetNotesUseCaseTest {
    @Test
    fun `returns notes sorted by date descending`() = runTest {
        val repo = FakeNoteRepository().apply {
            insertNote(Note(id = "1", title = "Old", createdAt = 1000L))
            insertNote(Note(id = "2", title = "New", createdAt = 2000L))
        }
        val useCase = GetNotesUseCase(repo)

        val result = useCase()

        assertThat(result.map { it.id }).isEqualTo(listOf("2", "1"))
    }

    @Test
    fun `maps error from repository`() = runTest {
        val repo = FakeNoteRepository().apply { shouldReturnError = true }
        val useCase = GetNotesUseCase(repo)

        val result = useCase()

        assertThat(result).isEqualTo(Result.Error(DataError.Local.UNKNOWN))
    }
}
```

---

## Mapper / DTO Conversion Tests

Test all conversions between layers (DTO → Domain → UI). These bugs are silent and only surface at runtime.

- **DTO → Domain** mappers live in `feature.<name>.data` as extension functions on the DTO/Entity.
- **Domain → UI** mappers live in `feature.<name>.presentation` (or `core.presentation` if shared across features) as extension functions on the domain model.

```kotlin
class NoteMapperTest {
    @Test
    fun `dto to domain maps all fields`() {
        val dto = NoteDto(id = "1", title = "Title", body = "Body", createdAt = 1234567890)
        val domain = dto.toNote()
        assertThat(domain.id).isEqualTo("1")
        assertThat(domain.title).isEqualTo("Title")
        assertThat(domain.createdAt).isEqualTo(1234567890)
    }

    @Test
    fun `domain to ui maps date string`() {
        val domain = Note(id = "1", title = "Title", createdAt = 0)
        val ui = domain.toNoteUi()
        assertThat(ui.dateLabel).isEqualTo("Jan 1, 1970")
    }

    @Test
    fun `handles null optional fields`() {
        val dto = NoteDto(id = "1", title = "Title", body = null, createdAt = 0)
        assertThat(dto.toNote().body).isEmpty()
    }
}
```

---

## Repository Tests

Test repositories with fake data sources to verify caching, aggregation, and error-handling logic.

```kotlin
class NoteRepositoryImplTest {
    private val local = FakeNoteLocalDataSource()
    private val remote = FakeNoteRemoteDataSource()
    private val repository = NoteRepositoryImpl(local, remote)

    @Test
    fun `cache hit returns local without calling remote`() = runTest {
        local.insert(Note(id = "1", title = "Cached"))

        val result = repository.getNotes()

        assertThat(result.isSuccess).isTrue()
        assertThat(remote.getNotesCallCount).isEqualTo(0)
    }

    @Test
    fun `cache miss fetches remote and saves to local`() = runTest {
        remote.notes = listOf(Note(id = "1", title = "Remote"))

        repository.getNotes()

        assertThat(local.getAll()).hasSize(1)
        assertThat(local.getAll().first().title).isEqualTo("Remote")
    }

    @Test
    fun `remote error falls back to local stale data`() = runTest {
        local.insert(Note(id = "1", title = "Stale"))
        remote.shouldReturnError = true

        val result = repository.getNotes()

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.first()?.title).isEqualTo("Stale")
    }
}
```

---

## DataSource Tests

### Local (Room) — Robolectric

Use an in-memory Room database with Robolectric. No Android device or emulator needed.

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoteDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: NoteDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.noteDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `insert and retrieve notes`() = runTest {
        val note = NoteEntity(id = "1", title = "Hello", body = "World")
        dao.insert(note)
        val result = dao.getAll()
        assertThat(result).hasSize(1)
        assertThat(result.first().title).isEqualTo("Hello")
    }
}
```

### Remote (Ktor) — MockEngine

Test Ktor calls without network using `MockEngine`.

```kotlin
class NoteRemoteDataSourceTest {
    @Test
    fun `get notes parses json correctly`() = runTest {
        val mockEngine = MockEngine { request ->
            assertThat(request.url.pathSegments).contains("notes")
            respond(
                content = ByteReadText("""[{"id":"1","title":"Hello"}]"""),
                status = HttpStatusCode.OK,
                headers = headersOf("Content-Type", "application/json")
            )
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json() }
        }
        val dataSource = NoteRemoteDataSource(client)

        val result = dataSource.getNotes()

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.first()?.title).isEqualTo("Hello")
    }

    @Test
    fun `maps 500 to network error`() = runTest {
        val mockEngine = MockEngine { respondError(HttpStatusCode.InternalServerError) }
        val client = HttpClient(mockEngine)
        val dataSource = NoteRemoteDataSource(client)

        val result = dataSource.getNotes()

        assertThat(result).isEqualTo(Result.Error(DataError.Network.SERVER_ERROR))
    }
}
```

---

## Edge Cases & Error Paths

Always test these scenarios. They are where silent bugs hide.

| Scenario | Why it matters |
|---|---|
| Empty list | `emptyList()` vs `null` handling |
| Single item | Off-by-one in pagination or indexing |
| Blank / empty string | `isBlank()` vs `isEmpty()` logic |
| Null in optional fields | Null-safety in mappers |
| Network timeout | User experience during poor connectivity |
| Server error (500) | Graceful degradation |
| Unauthorized (401) | Token refresh or logout trigger |
| Offline mode | Cache fallback behavior |
| Malformed JSON | Parser resilience |
| Duplicate IDs | Database constraint or merge logic |

```kotlin
@Test
fun `empty list emits empty state, not error`() = runTest {
    val viewModel = NoteListViewModel(FakeNoteRepository())
    viewModel.state.test {
        assertThat(awaitItem().notes).isEmpty()
        assertThat(awaitItem().isEmptyState).isTrue()
    }
}
```

---

## SavedStateHandle and Process Death

Instantiate `SavedStateHandle` directly — no mocking needed. Test state restoration to prevent regressions in process death scenarios.

```kotlin
@Test
fun `restores scroll position after process death`() = runTest {
    val savedStateHandle = SavedStateHandle(mapOf("scrollIndex" to 5, "scrollOffset" to 120))
    val viewModel = NoteListViewModel(savedStateHandle, FakeNoteRepository())

    assertThat(viewModel.state.value.scrollIndex).isEqualTo(5)
    assertThat(viewModel.state.value.scrollOffset).isEqualTo(120)
}
```

---

## Room Migration Tests

Whenever an entity or schema changes, write a migration test. Untested migrations cause crashes on app update.

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2_addsBodyColumn() {
        var db = helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO notes VALUES ('1', 'Title')")
        }
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)
        val cursor = db.query("SELECT * FROM notes")
        assertThat(cursor.columnNames).asList().contains("body")
    }

    companion object {
        private const val TEST_DB = "test-db"
    }
}
```

---

## DI Verification (`checkModules`)

After adding or modifying Koin modules, verify that the dependency graph resolves correctly.

```kotlin
class KoinModulesTest : KoinTest {
    @Test
    fun `verify all modules resolve`() {
        startKoin {
            androidContext(mockk(relaxed = true))
            modules(appModule, dataModule, domainModule)
        }

        getKoin().checkModules()
    }
}
```

This catches missing bindings, circular dependencies, and constructor mismatches at test time instead of runtime.

---

## Screenshot / Golden Tests (Paparazzi)

Use Paparazzi to detect visual regressions in Compose components without devices or emulators.

```kotlin
class NoteListScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi()

    @Test
    fun noteList_withItems() {
        paparazzi.snapshot {
            EmuHubTheme {
                NoteListScreen(
                    state = NoteListState(
                        notes = listOf(
                            NoteUi("1", "Super Mario Bros", "NES"),
                            NoteUi("2", "The Legend of Zelda", "NES")
                        )
                    ),
                    onAction = {}
                )
            }
        }
    }

    @Test
    fun noteList_empty() {
        paparazzi.snapshot {
            EmuHubTheme {
                NoteListScreen(state = NoteListState(notes = emptyList()), onAction = {})
            }
        }
    }
}
```

Run `paparazzi` task to record baselines, then `paparazziVerify` in CI to catch visual regressions.

---

## Custom Utility Tests

Test any custom extension function, Modifier, or helper class. These are reused across the codebase and regressions affect many screens.

### Flow Extensions

```kotlin
class FlowExtensionsTest {
    @Test
    fun `throttleFirst emits first then skips within window`() = runTest {
        val flow = flowOf(1, 2, 3).throttleFirst(1000L)
        val result = flow.toList()
        assertThat(result).isEqualTo(listOf(1))
    }
}
```

### Custom Modifiers

```kotlin
class ModifierExtensionsTest {
    @Test
    fun `thenIf applies modifier when true`() {
        var applied = false
        val modifier = Modifier.thenIf(true) {
            applied = true
            Modifier.padding(8.dp)
        }
        // Assert structure or apply in a Compose test
    }
}
```

### String / Date Parsers

```kotlin
class DateParserTest {
    @Test
    fun `parses ISO date to display format`() {
        assertThat(parseDisplayDate("2024-03-15T10:30:00Z")).isEqualTo("Mar 15, 2024")
    }

    @Test
    fun `returns fallback for invalid date`() {
        assertThat(parseDisplayDate("invalid", fallback = "Unknown")).isEqualTo("Unknown")
    }
}
```

---

## Fake Repositories

Prefer **fakes** (not mocks) for repository dependencies. A fake is a simple in-memory implementation:

```kotlin
class FakeNoteRepository : NoteRepository {
    private val notes = mutableListOf<Note>()
    var shouldReturnError = false

    override suspend fun getNotes(): Result<List<Note>, DataError.Local> {
        return if (shouldReturnError) Result.Error(DataError.Local.UNKNOWN)
        else Result.Success(notes.toList())
    }

    override suspend fun insertNote(note: Note): EmptyResult<DataError.Local> {
        notes.add(note)
        return Result.Success(Unit)
    }
}
```

---

## When to Inject Dispatchers

Only inject `CoroutineDispatcher` into a class when:
1. It dispatches to a non-main dispatcher (e.g., `IO`), AND
2. That class is directly unit-tested.

ViewModels that only use `viewModelScope` do not need injected dispatchers. Use `Dispatchers.setMain()` in tests instead.

If a non-ViewModel class uses `withContext(Dispatchers.IO)` and is unit-tested, inject the dispatcher:

```kotlin
class ImageCompressor(private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {
    suspend fun compress(bytes: ByteArray): ByteArray = withContext(ioDispatcher) { ... }
}

// In test:
val compressor = ImageCompressor(ioDispatcher = UnconfinedTestDispatcher())
```

---

## Integration and E2E Tests

Write integration tests where database/network interactions are non-trivial. Write E2E tests for complex user flows using `ComposeTestRule`:

```kotlin
@get:Rule
val composeTestRule = createComposeRule()

@Test
fun noteList_displaysNotes_afterLoad() {
    composeTestRule.setContent {
        NoteListScreen(
            state = NoteListState(notes = listOf(NoteUi("1", "Hello", "Mar 15"))),
            onAction = {}
        )
    }
    composeTestRule.onNodeWithText("Hello").assertIsDisplayed()
}
```

---

## Robot Pattern (Complex UI / E2E Tests)

For complex end-to-end or multi-step UI tests, use the **Robot Pattern** to separate test intent from Compose interactions. A robot encapsulates all `composeTestRule` interactions for a screen, keeping tests readable and DRY.

### Structure

Every robot function returns `this` so calls can be chained like a builder:

```kotlin
// Robot class — owns all UI interactions for the screen
class NoteListRobot(private val composeTestRule: ComposeContentTestRule) {

    fun setContent(
        state: NoteListState,
        onAction: (NoteListAction) -> Unit = {}
    ) = apply {
        composeTestRule.setContent {
            NoteListScreen(state = state, onAction = onAction)
        }
    }

    fun assertNoteVisible(title: String) = apply {
        composeTestRule.onNodeWithText(title).assertIsDisplayed()
    }

    fun clickNote(title: String) = apply {
        composeTestRule.onNodeWithText(title).performClick()
    }

    fun assertEmptyState() = apply {
        composeTestRule.onNodeWithTag("empty_state").assertIsDisplayed()
    }
}
```

### Usage in Tests

```kotlin
class NoteListScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val robot by lazy { NoteListRobot(composeTestRule) }

    @Test
    fun displaysNotes_afterLoad() {
        robot
            .setContent(NoteListState(notes = listOf(NoteUi("1", "Hello", "Mar 15"))))
            .assertNoteVisible("Hello")
    }

    @Test
    fun showsEmptyState_whenNoNotes() {
        robot
            .setContent(NoteListState(notes = emptyList()))
            .assertEmptyState()
    }

    @Test
    fun clickingNote_triggersAction() {
        var clickedId: String? = null
        robot
            .setContent(
                state = NoteListState(notes = listOf(NoteUi("1", "Hello", "Mar 15"))),
                onAction = { if (it is NoteListAction.OnNoteClick) clickedId = it.noteId }
            )
            .assertNoteVisible("Hello")
            .clickNote("Hello")
    }
}
```

**When to use:** Apply the robot pattern when a screen has 3+ UI test cases, when multiple tests share the same setup/assertion sequences, or when testing complex multi-step user flows (e.g., fill form → submit → assert result).

---

## What to Test

- Unit-test **every** ViewModel, UseCase, Mapper, Repository, and non-trivial utility.
- Test **all error paths**: empty lists, nulls, network failures, timeout, unauthorized.
- Test **Room migrations** whenever an entity or schema changes.
- Verify **DI modules** compile and resolve after adding new dependencies.
- Write **screenshot tests** for design system components and critical screens.
- Use fakes over mocks where possible — fakes are simpler and catch more real bugs.
- Write integration tests where DB/network interactions are non-trivial.
- Write E2E Compose tests for critical user flows.
- Use the robot pattern for complex UI/E2E tests with multiple test cases or shared interaction sequences.
