---
name: android-module-structure
description: Package-level layout and dependency rules for Android/KMP projects organized within a single Gradle module. Use this skill whenever setting up a new Android/KMP project, deciding where a new feature package should live, asking "how should I structure this", creating a new feature, adding a core package, working with version catalogs, or making any decision about project-level architecture. Trigger on phrases like "set up the project", "add a module", "create a feature", "how should I structure", "project structure", "convention plugin", "build-logic", or "where does X live".
---

# Android / KMP Package Structure

## Core Philosophy

- **Feature-layered organization**: split by feature first, then by layer within each feature.
- **Clean Architecture layers**: `presentation` → `domain` ← `data`. Domain is innermost and depends on nothing.
- **Code lives in a feature package unless it is needed by more than one feature** — then it moves to the appropriate `core` package.
- Features may depend on the **domain** layer of other features. Cross-feature dependencies in `data` or `presentation` are prohibited — shared logic in those layers belongs in `core.*`.

> **Note on "modules"**: In this skill, the term "module" refers to a logical unit of organization (a package), not a Gradle module. All code lives inside the single `:app` module. Visibility boundaries between features are enforced by convention and code review rather than Gradle `internal` visibility.

---

## Package Layout

```
dev.italopaulino.emuhub/
├── core/
│   ├── domain/              ← Shared domain models, repository interfaces, error types, Result
│   ├── data/                ← Shared data logic, Ktor HttpClient factory, shared network/DB helpers
│   ├── presentation/        ← Shared UI utilities (ObserveAsEvents, UiText, etc.)
│   ├── designsystem/        ← Reusable Compose components, colors, theme, typography
│   └── database/            ← @Database class, Database provider, migrations ONLY
├── feature/
│   └── <name>/
│       ├── domain/          ← Feature-specific domain models, repo interfaces, error types
│       ├── data/            ← Repo & DataSource implementations + interfaces, DTOs, mappers, Room Entities & DAOs
│       └── presentation/    ← ViewModel, screen composables, state, actions, events
└── di/                      ← Koin modules (centralized or split by feature)
```

For standalone, self-contained concerns that involve meaningful complexity (multiple classes, configuration, or a non-trivial API surface), create a dedicated package under `core` (e.g., `core.location`, `core.analytics`). Do not create a separate package for a single class or a trivial utility — that belongs in an existing `core` package instead.

### Room Database Distribution

- **Per-feature**: Room Entities and DAOs live inside `feature.<name>.data`.
- **Centralized**: The `@Database` class, the `Database` instance provider/factory, and all migrations live in `core.database`.
- Features access the database by importing `core.database` and using their own DAOs/entities.

---

## Dependency Rules

| Layer | May depend on |
|---|---|
| `presentation` | `domain` (own feature), `domain` (other features), `core.domain`, `core.presentation`, `core.designsystem` |
| `data` | `domain` (own feature), `core.domain`, `core.data`, `core.database` |
| `domain` | `core.domain` and `domain` (other features) — never `data` or `presentation` |
| `:app` / DI | everything (wires all packages) |

**Every** layer and package may access `core.domain`.

---

## Build Configuration

Because this is a single-module project, there are **no Gradle convention plugins** or `:build-logic` module.

- Manage all dependencies directly in the `:app` module's `build.gradle(.kts)`.
- Use **version catalogs** (`gradle/libs.versions.toml`) for all dependency and version management. No hardcoded versions in build files.
- Feature packages do not require any Gradle configuration to be added; simply create the package and start writing code.

---

## Key Libraries

| Concern | Library |
|---|---|
| DI | Koin |
| Networking | Ktor Client |
| Local DB | Room |
| Preferences | DataStore |
| Navigation | Compose Navigation (type-safe) |
| Serialization | KotlinX Serialization (Ktor + Nav routes) |
| Image loading | Coil |
| Logging | Kermit |
| Async | Coroutines + Flow |
| Background tasks | WorkManager |
| Secrets | `local.properties` + `BuildConfig` (Android); `BuildKonfig` (KMP) |
| Testing | JUnit5, Turbine, AssertK, `kotlinx-coroutines-test` |
| UI testing | `ComposeTestRule` |

---

## Checklist: Adding a New Feature Package

- [ ] Create `feature.<name>.domain`, `feature.<name>.data`, and `feature.<name>.presentation` packages
- [ ] Register feature-specific Koin modules in `di/` (or a `di` package inside the feature if preferred)
- [ ] Verify no cross-feature `data` or `presentation` dependencies are introduced (`domain` may be shared)
- [ ] If logic is shared across 2+ features, extract to the appropriate `core` package
- [ ] If the feature requires local persistence, create Room Entities and DAOs inside `feature.<name>.data`
