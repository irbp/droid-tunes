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

---

## Screens

| Screen | Description |
|--------|-------------|
| **Splash** | Branded splash screen with a custom shake animation. |
| **Songs (Home)** | Search songs with debounced input, paginated results, and a "Recently Played" section powered by local cache. |
| **Album** | Album details with a collapsible parallax header, track listing, and pull-to-refresh. |
| **Player** | Full playback controls (play/pause, skip forward/backward, seek slider, repeat toggle), timeline display, and a background playback service. |
| **More Options** | Bottom sheet for contextual actions (e.g., view album). |

---

## Tech Stack

| Concern | Library |
|---|---|
| Language | Kotlin 2.3.20 |
| UI | Jetpack Compose (BOM 2026.04.01) |
| Architecture | MVVM + MVI (State / Action / Event) |
| Async | Kotlin Coroutines + Flow |
| DI | Koin 4.2.1 |
| Networking | Ktor Client 3.4.3 |
| Local DB | Room 2.8.4 |
| Image Loading | Coil 3.4.0 |
| Audio Playback | ExoPlayer (Media3 1.10.0) with `MediaSessionService` |
| Navigation | Compose Navigation (type-safe, KotlinX Serialization) |
| Static Analysis | ktlint + Detekt (`detekt-compose`) |
| Architecture Tests | Konsist |
| Unit Testing | JUnit4, Turbine, AssertK, kotlinx-coroutines-test |

---

## Architecture Highlights

- **Single Gradle module (`:app`)** organized by **feature first**, then by **Clean Architecture layer** (`domain`, `data`, `presentation`).
- **Room is the single source of truth** for offline-first features. The UI observes database `Flow`s; network responses are always persisted locally before being displayed.
- **MVI in Presentation**: every screen uses a unidirectional data flow with `State` (StateFlow), `Action` (user intent), and `Event` (one-time side effects like snackbars).
- **Cross-feature communication** happens only through shared `domain` models and callback lambdas wired in `:app` — features never import each other's routes or ViewModels.
- **Replaceable network layer**: a `NetworkClient` interface lives in `network/`, with the Ktor implementation isolated so the API layer can be swapped without touching features.
- **Typed errors everywhere**: `Result<T, E>` flows from data → domain → presentation, where they are mapped to `UiText` for user-facing messages.

---

## Feature Checklist

### Core Requirements

- [x] Kotlin
- [x] MVVM architecture
- [x] Unit tests implementation (JUnit4)
- [x] API results pagination (manual offset / limit)
- [x] Kotlin Coroutines + Flow
- [x] Jetpack Compose
- [x] Replaceable network abstraction layer
- [x] Offline-first cache (Room) + "recently played" on home
- [x] Error / state handling
- [x] Pull to refresh
- [x] Forward / backward on player
- [x] Song timeline display + drag-to-seek slider
- [x] Accessibility (content descriptions, semantic properties)

### Extras

- [x] **MVI pattern** with `State`, `Action`, and `Event` on every screen.
- [x] **Type-safe navigation** using KotlinX Serialization route objects.
- [x] **Background playback** via `MediaSessionService` with proper audio attributes and notification integration.
- [x] **Audio caching** using Media3's `SimpleCache` + `CacheDataSource`.
- [x] **Search debounce** (300ms) and query validation in the domain layer.
- [x] **Process death handling** using `SavedStateHandle` where appropriate.
- [x] **Architecture tests** (Konsist) enforcing:
  - Domain purity (no Android/Compose/Ktor/Room imports)
  - Layer isolation (presentation does not depend on data/network)
  - Feature independence (no cross-feature data/presentation imports)
  - MVI conventions and DI rules
- [x] **Static analysis pipeline**: ktlint + Detekt run automatically via lefthook on every commit.
- [x] **Custom splash screen animation**.
- [x] **Repeat mode toggle** on the player.
- [x] **Album parallax header** with scroll-driven alpha/translation animation.

---

## Testing Strategy

The project contains **52 test files** covering unit tests for ViewModels, UseCases, Repositories, Data Sources, Mappers, and Architecture rules. Fakes are preferred over mocks.

Run all checks with:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest
```

---

## Getting Started

1. Clone the repository.
2. Open in Android Studio (Ladybug or newer recommended).
3. Sync Gradle.
4. Run on an emulator or device with API 24+.

No extra setup or API keys are required — the app connects directly to the public iTunes Search API.

---

## License

This project is for evaluation purposes.
