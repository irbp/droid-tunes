<p align="center">
  <img src="art/ic_launcher.png" width="120" alt="DroidTunes Icon"/>
</p>

<h1 align="center">DroidTunes</h1>

<p align="center">
  An Android music discovery and playback app built around the <a href="https://developer.apple.com/library/archive/documentation/AudioVideo/Conceptual/iTuneSearchAPI/Searching.html">Apple iTunes Search API</a>.
</p>

<p align="center">
  Search for songs, browse albums, play 30-second previews, and keep track of recently played tracks, all with an offline-first experience.
</p>

> **Architecture deep dive**: see [`ARCHITECTURE.md`](ARCHITECTURE.md) for a thorough breakdown of the Clean Architecture setup, MVI pattern, package structure, dependency rules, and data flow diagrams.

***

## Overview

DroidTunes is an Android architecture case study that demonstrates how to build a modern, scalable, and testable app within a single Gradle module. The project is designed to showcase engineering decisions, from feature decoupling to typed error handling, without hiding complexity behind overly abstract libraries.

The app consumes the iTunes Search API to search for songs, displays paginated results, maintains an offline-first local cache with Room, and plays 30-second previews via ExoPlayer with background playback support.

***

## What the Project Demonstrates

The app is composed of five main screens, each designed to exercise a different aspect of the architecture:

| Screen | What it demonstrates technically |
|--------|----------------------------------|
| **Splash** | Branded splash screen with a custom shake animation, implemented using the Compose Animation API. |
| **Songs (Home)** | Search with debounce (300ms), manual pagination via offset/limit, pull-to-refresh, and a "Recently Played" section powered by local Room cache. |
| **Album** | Album details with a collapsible parallax header, scroll-driven alpha/translation, and pull-to-refresh. |
| **Player** | Full playback controls (play/pause, skip forward/backward, seek slider, repeat toggle), timeline display, and background playback via `MediaSessionService`. |
| **More Options** | Bottom sheet for contextual actions, demonstrating communication between UI and ViewModel via Actions. |

***

## Architecture & Code Organization

The project follows **Clean Architecture** within a single Gradle module `:app`. The organization is **feature-first**: each feature (`songs`, `album`, `player`, etc.) contains its own `domain`, `data`, and `presentation` layers. This keeps code localized and makes mental navigation easier when working on a specific functionality.

The `domain` layer is **pure Kotlin**, with no Android, Compose, Ktor, or Room imports. This ensures business rules are testable in isolation and that the app core does not depend on frameworks. The `data` and `presentation` layers never communicate directly across features; when sharing is needed, code moves to the appropriate `core.*` packages.

For the complete dependency rules, package diagrams, and code examples, see [`ARCHITECTURE.md`](ARCHITECTURE.md).

***

## Offline-First & Data Flow

The central principle of the data flow is that **Room is the single source of truth**. The UI never observes network responses directly. It consumes `Flow`s from the local database. When a user performs a search, the following happens:

1. The ViewModel triggers an Action.
2. The UseCase validates input and calculates pagination parameters.
3. The Repository fetches from the remote API via Ktor.
4. On success, data is persisted to Room.
5. Room emits an update on the `Flow` observed by the ViewModel.
6. The UI recomposes with the new data.

This approach ensures the app works offline by default. If the network fails, the Repository automatically falls back to locally cached data, keeping the user experience intact. The "Recently Played" section on the home screen is a direct example of this pattern: it is simply a Room `Flow` ordered by `lastPlayedAt`.

***

## UI Pattern: Unidirectional MVI

All screens follow a strict MVI pattern with unidirectional data flow:

- **State**: a single immutable `data class` holding all UI state.
- **Action**: a `sealed interface` representing all user intents.
- **Event**: a `sealed interface` for one-time side effects (snackbars, programmatic navigation).
- **ViewModel**: owns the `StateFlow<State>`, processes Actions, and emits Events via `Channel`.

Application state lives exclusively in the ViewModel. We do not use `remember` or `rememberSaveable` for app state. This centralizes state logic and makes behavior predictable and testable. The split between `Root` (ViewModel injection) and `Screen` (pure rendering) allows UI composables to be previewed independently.

For code examples and sequence diagrams of the MVI cycle, see [`ARCHITECTURE.md`](ARCHITECTURE.md#presentation-layer-mvi).

***

## Decoupled Navigation

Navigation uses **Compose Navigation with type-safe routes** via KotlinX Serialization. Each feature exposes its own nav graph as a `NavGraphBuilder` extension function. The crucial point is that **features never import routes from other features**. Cross-feature communication happens exclusively through callback lambdas that are wired in the `:app` module.

This means the `feature.songs` module does not know about `PlayerRoute` or `AlbumRoute`. It only exposes lambdas like `onNavigateToPlayer` and `onNavigateToAlbum`, and the `NavHost` in `:app` connects those lambdas to the actual routes. This pattern eliminates coupling between features and allows new screens to be added without modifying existing code in other features.

***

## Playback & Media Experience

Audio playback is implemented with **ExoPlayer (Media3)** wrapped in a `MediaSessionService`. This allows playback to continue in the background with the screen off or while the user navigates to other screens.

The player also implements audio caching via `SimpleCache` + `CacheDataSource`, which improves the experience when replaying recently played previews. Controls include play/pause, skip forward/backward, seek slider, and repeat mode toggle, all exposed through a dedicated ViewModel that isolates media logic from the UI.

***

## Typed Error Handling

The project adopts a generic `Result<T, E>` wrapper that flows through all layers, from `data` to `presentation`. Expected errors (network timeout, disk full, invalid input) are never propagated as exceptions; they are caught at the responsible layer and converted to `Result.Error`.

In the presentation layer, these typed errors are mapped to `UiText` via extension functions like `.toUiText()`. This completely decouples error messages from the UI away from data layer implementation details, and makes error testing more deterministic, so we know exactly which error type can be returned in each scenario.

***

## Quality, Tests & Code Guardians

The test base contains **52 test files** covering ViewModels, UseCases, Repositories, DataSources, Mappers, and architecture rules. The philosophy is to **prefer fakes over mocks** whenever possible. This makes tests less fragile to internal refactorings and closer to real behavior.

Beyond unit tests, we use **Konsist** for architecture tests that run as part of the CI/CD suite. These tests guarantee at compile time that:

- The `domain` layer stays pure (no Android/Compose/Ktor/Room imports)
- There are no cross-feature imports between `data` or `presentation` layers
- The MVI pattern is followed consistently (State is a data class, Action/Event are sealed interfaces)
- Naming conventions are respected
- Dependency injection follows the defined scoping rules

The quality pipeline also includes **ktlint** and **Detekt** (with the `detekt-compose` ruleset enabled), run automatically via **lefthook** on every `pre-commit`. Any violation fails the build.

***

## Technical Decisions & Trade-offs

Here are some of the most relevant engineering decisions and the reasoning behind them:

**Single module (`:app`) vs. multi-module**
We chose a single Gradle module to keep the build simple and avoid the cognitive overhead of managing inter-module dependencies in a project of limited scope. Feature separation is done by packages and enforced by convention + Konsist tests, which provides most of the benefits of modularization without the Gradle configuration complexity.

**Koin vs. Hilt**
Koin was chosen for its configuration simplicity and because it does not require annotation processing at compile time (kapt/ksp), which reduces build time in smaller projects. Each feature declares exactly one Koin module that aggregates all of its dependencies.

**Ktor vs. Retrofit**
Ktor Client was chosen for being 100% Kotlin and allowing the network abstraction (`NetworkClient`) to be a pure Kotlin interface, with no dependency on library annotations. This makes the network layer easily swappable.

**Manual pagination vs. Paging3**
We implemented manual pagination via offset/limit in the ViewModel to demonstrate full control over loading state and greater flexibility in the "hasMorePages" logic. In a larger production app, Paging3 could be a valid choice, but the manual implementation here serves to highlight the explicit state pattern.

**JUnit4 vs. JUnit5**
The project uses JUnit4 for direct compatibility with the Android testing ecosystem (especially for instrumented tests when needed) and for the maturity of support in Android Gradle plugins. The combination of Turbine + AssertK + kotlinx-coroutines-test provides modern enough APIs for Flow testing without needing JUnit5.

***

## Setup & Running

1. Clone the repository.
2. Open in Android Studio (Ladybug or newer recommended).
3. Sync Gradle.
4. Run on an emulator or device with API 24+.

No additional setup or API keys are required. The app connects directly to the public iTunes Search API.

To run quality checks:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest
```

***

## License

This project is for evaluation purposes.
