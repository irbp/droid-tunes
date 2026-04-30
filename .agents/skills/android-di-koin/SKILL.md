---
name: android-di-koin
description: |
  Koin dependency injection setup for Android/KMP - module definitions per layer, ViewModel injection, assembling modules in :app, and koinViewModel() in composables. Use this skill whenever setting up Koin, defining a DI module, providing a repository or ViewModel, injecting a dependency, or wiring modules in the Application class. Trigger on phrases like "set up Koin", "add a Koin module", "inject a dependency", "DI module", "koinViewModel", "provide a ViewModel", "startKoin", or "single/viewModel/factory".
---
 
# Android / KMP Dependency Injection (Koin)
 
## Principles
 
 - Each feature declares **exactly one** Koin module in its `di` package, aggregating all data and presentation dependencies.
 - Core modules (`cache`, `network`, `database`) remain explicit in `:app`.
 - No intermediate layer modules are allowed inside a feature.
 - In Compose root composables, always inject ViewModels via `koinViewModel()`.
 
---
 
## Module Definitions

Prefer the constructor-reference overloads (`singleOf`, `viewModelOf`, `factoryOf`) — they are more concise and let Koin resolve parameters automatically. Only fall back to the lambda overloads (`single { ... }`, `viewModel { ... }`, `factory { ... }`) when constructor injection alone is not enough, e.g. when you need to call a factory method, pass a named/qualified dependency, or do post-construction setup.

### Feature module (single module per feature)

```kotlin
// feature.notes.di
val notesFeatureModule = module {
    // data
    singleOf(::RoomNoteRepository) { bind<NoteRepository>() }

    // presentation
    viewModelOf(::NoteListViewModel)
    viewModelOf(::NoteDetailViewModel)
}
```

### Core module (example)

```kotlin
// core.di
val coreDataModule = module {
    // singleOf works when the class has a single injectable constructor
    singleOf(::SessionPreferences)

    // Lambda overload needed here — calling a factory method, not a constructor
    single { HttpClientFactory.create(get()) }
    single { createDataStore(get()) }
}
```
 
---
 
## Assembly in `:app`
 
 Register all modules in the `Application` class:
 
 ```kotlin
 class App : Application() {
     override fun onCreate() {
         super.onCreate()
         startKoin {
             androidContext(this@App)
             modules(
                 // core
                 coreDataModule,
                 // features (single module per feature)
                 notesFeatureModule,
                 authFeatureModule,
                 // ...
             )
         }
     }
 }
 ```
 
---
 
## Injecting in Composables
 
Always use `koinViewModel()` in Root composables:
 
```kotlin
@Composable
fun NoteListRoot(
    onNavigateToDetail: (String) -> Unit,
    viewModel: NoteListViewModel = koinViewModel()
) { ... }
```
 
Never pass ViewModels down the composable tree — inject at the Root level only.
 
---
 
## Scoping Rules

| Scope | Preferred form | Fallback form | When to use |
|---|---|---|---|
| Singleton | `singleOf(::Impl) { bind<Interface>() }` | `single { ... }` | One instance for the app lifetime (repositories, HttpClient, DB) |
| ViewModel | `viewModelOf(::MyViewModel)` | `viewModel { ... }` | ViewModel instances scoped to their lifecycle |
| Factory | `factoryOf(::Impl)` | `factory { ... }` | New instance on every injection (rare — prefer singleton or ViewModel) |

Use the `*Of` constructor-reference form by default. Only use the lambda form when you cannot express the binding with a constructor reference (factory methods, named qualifiers, manual setup).
 
---
 
## Naming Conventions
 
 | Thing | Convention | Example |
 |---|---|---|
 | Feature Koin module | `<feature>FeatureModule` | `notesFeatureModule`, `authFeatureModule` |
 | Core Koin module | `<layer>Module` | `networkModule`, `databaseModule` |
 
---
 
## Checklist: Adding DI for a New Feature
 
 - [ ] Define a single `val <feature>FeatureModule = module { ... }` in `feature.<name>.di`, including all data and presentation dependencies
 - [ ] Register the `<feature>FeatureModule` in `:app`'s `startKoin { modules(...) }`
 - [ ] Use `koinViewModel()` in all Root composables
 