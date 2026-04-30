# AGENTS.md

This is an Android code challenge project: a music player app that consumes the Apple iTunes Search API.

## Features
- **Splash Screen**
- **Songs / Search Screen** (Home) — text search, paginated results, offline-first cache, "recently played" section, pull-to-refresh
- **Song Details / Player Screen** — playback with ExoPlayer, timeline, play/pause, forward/backward, optional seek slider
- **Album Screen** — album details
- **More Options Bottom Sheet**

---

## Agent Guidelines

- **Use the `question` tool** for clarifications, ambiguities, or when trade-offs need user input.
- **Use the `test-engineer` subagent** (`.opencode/agents/test-engineer.md`) for test planning, coverage analysis, and test implementation.

---

## Available Skills

Use these skills when the matching trigger/concept appears in the task:

| Skill | When to invoke                                                                                                                                                                                                             |
|---|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `android-cli` | Android docs, environment diagnostics, SDK management, project creation, or deployment tasks.|
| `android-module-structure` | Creating a new feature package, deciding where a class/file belongs, or setting up the package layout.                                                                                                                     |
| `android-data-layer` | Creating data sources, repositories, DTOs, mappers, Room entities/DAOs, or Ktor network calls.                                                                                                                             |
| `android-error-handling` | Defining `Result<T,E>`, `DataError`, safe call helpers, or mapping errors to `UiText`.                                                                                                                                     |
| `android-di-koin` | Setting up Koin modules, wiring dependencies, or injecting ViewModels with `koinViewModel()`.                                                                                                                              |
| `android-navigation` | Defining routes, nav graphs, or navigating between screens.                                                                                                                                                                |
| `android-presentation-mvi` | Creating any screen: `State`, `Action`, `Event`, `ViewModel`, `Root`/`Screen` composables.                                                                                                                                 |
| `android-compose-ui` | Writing composables, previews, animations, modifiers, or accessibility attributes.                                                                                                                                         |
| `android-testing` | Writing tests for ViewModels, repositories, data sources, mappers, or UI. **Use JUnit4.**                                                                                                                                  |

---

## Available Subagents

| Subagent | Location | When to invoke |
|---|---|---|
| Test Engineer | `.opencode/agents/test-engineer.md` | Writing new tests, reviewing coverage, or identifying missing test scenarios for ViewModels, UseCases, Repositories, Mappers, DataSources, or Compose screens. Loads the `android-testing` skill automatically. |

---

## Architecture

- **Single Gradle module** (`:app`).
- **Feature-first packages**: each feature lives in its own package with `domain`, `data`, and `presentation` subpackages.
- **Features may depend on the `domain` layer of other features**. `data` and `presentation` layers must remain isolated — shared code in those layers goes to the appropriate `core.*` package.
- **Clean Architecture layers**: `presentation` → `domain` ← `data`.
- **Room** is the single source of truth for offline-first data.
- **Cross-feature navigation** happens via callback lambdas, never by importing routes from other features.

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
| Audio playback | ExoPlayer |
| Testing | **JUnit4**, Turbine, AssertK, kotlinx-coroutines-test |
| Pagination | Manual (offset / limit via ViewModel state) |

---

## Setup / Boilerplate

The project already contains the base setup: Koin `Application` class, `HttpClientFactory`, Room `Database` class, theme, and Gradle dependencies. Agents should focus on **feature implementation and tests**, not recreating boilerplate.

---

## Feature Packages

Each feature's `data` and `presentation` layers are independent and must not import from other `feature.*` packages. The `domain` layer may be imported across features.

Each feature must expose **exactly one** DI module, declared in a `di` package at the feature root (e.g. `feature.songs.di.songsFeatureModule`). This single module aggregates all dependency declarations for the feature — data sources, repositories, use cases, and ViewModels. No intermediate layer modules are allowed inside a feature.

- `feature.splash` — Splash screen.
- `feature.search` — iTunes search, paginated list, offline-first cache, pull-to-refresh, "recently played" on home.
- `feature.player` — ExoPlayer integration, timeline, controls (play/pause, forward, backward, optional seek). Depends on `feature.search.domain` for play-history tracking.
- `feature.album` — Album details screen.
- `feature.moreoptions` — More options bottom sheet.

---

## Golden Rules

1. **No cross-feature dependencies in `data` or `presentation`.** The `domain` layer may be shared across features. If `data` or `presentation` code is needed by two or more features, move it to `core.*`.
2. **State lives in the ViewModel** (`StateFlow`). Never use `remember` / `rememberSaveable` for application state.
3. **Inject ViewModels only in `Root` composables** using `koinViewModel()`. Never pass them down the tree.
4. **Navigation without ViewModel logic** (e.g. tapping a list item) should be handled directly in the UI, not via a ViewModel `Event`.
5. **Separate DTOs, Domain Models, and UI Models.** Use extension-function mappers in the data layer.
6. **Never throw exceptions for expected failures.** Catch and convert to `Result.Error` at the responsible layer.
7. **Room is the single source of truth** for offline-first features. Expose DB `Flow`s to the ViewModel.
8. **Data source interfaces** must live in `data` so the API implementation can be swapped without affecting other layers.
9. **Prefer fakes over mocks** in unit tests.
10. **Map every user-facing error** to `UiText` via `.toUiText()` extension functions.
11. **Follow Conventional Commits** (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`) for all commits.

---

## Quality Gates & Static Analysis

The project uses **ktlint** and **Detekt** to enforce code style and static analysis. Both run automatically via **lefthook** on every `pre-commit`.

### ktlint
- **Scope**: Formatting (indentation, spacing, imports, trailing commas, etc.).
- **Plugin**: `org.jlleitschuh.gradle.ktlint`.
- **How to run**:
  - Check: `./gradlew ktlintCheck`
  - Auto-format: `./gradlew ktlintFormat`
- **Config**: `.editorconfig` overrides specific rules (e.g. `ktlint_function_naming_ignore_when_annotated_with=Composable`).

### Detekt
- **Scope**: Static analysis for code smells, complexity, and Compose-specific rules.
- **Plugin**: `io.gitlab.arturbosch.detekt`.
- **How to run**:
  - Check: `./gradlew detekt`
  - Report: `app/build/reports/detekt/detekt.html`
- **Config**: `detekt.yml` at the project root.
  - `formatting` ruleset is **disabled** (ktlint already covers formatting).
  - `detekt-compose` ruleset is **enabled** (`ModifierMissing`, `ComposeNaming`, `ComposeRememberMissing`, etc.).
  - Clean Code thresholds are enforced (e.g. `LongMethod` max 30 lines, `CyclomaticComplexMethod` max 10).
  - **Composables and tests are exempt** from certain rules (`LongParameterList`, `LongMethod`, `MagicNumber`, etc.) because Compose and test code have legitimate structural differences.
- **Build blocking**: `ignoreFailures = false`. Any Detekt violation fails the build.

### Task Completion Checklist

Whenever you finish implementing a task, **always run** the quality checks individually before considering it done:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest
```

This runs:
1. `ktlintCheck` — formatting verification
2. `detekt` — static analysis
3. `testDebugUnitTest` — unit tests

**Never skip running tests after implementing or refactoring code.** If any step fails, fix the issues before finishing the task.

---

## Challenge Requirements Checklist

- [ ] Kotlin
- [ ] MVVM architecture
- [ ] Tests implementation (JUnit4)
- [ ] API results pagination (manual offset/limit)
- [ ] Kotlin Coroutines + Flow
- [ ] Jetpack Compose
- [ ] Replaceable network abstraction layer (interface in `domain`, implementation in `data`)
- [ ] Offline-first cache (Room) + "recently played" on home
- [ ] Error / state handling
- [ ] Pull to refresh
- [ ] Forward / backward on player
- [ ] Song timeline display (mandatory); drag-to-seek (optional)
- [ ] Accessibility
