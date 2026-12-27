# Design

## Context

See proposal.md for motivation. The project is an unmodified Android Studio Compose starter:

- One `:app` module, package `com.example.jotlist`, with `MainActivity`, a Material 3 theme and the example tests.
- AGP 9.5.3 with its built-in Kotlin support (2.2.10), Gradle 9.6.0, Compose BOM 2026.02.01, minSdk 24, compile/target SDK 37. The configuration cache is on.
- No database, dependency injection, navigation, ViewModel or annotation processing setup.
- `android:allowBackup="true"`, with sample backup rules that exclude nothing, so app data would be eligible for cloud backup.
- The template limited release code optimization to the `androidx`, `kotlin` and `kotlinx` packages (see Release optimization).

## Goals / Non-Goals

**Goals:**

- A small structure where storage, screen state and UI can each be tested separately.
- One source of truth for notes, so that no screen needs refresh code.

**Non-Goals:**

- Multiple modules, or use case classes. ViewModels call `NoteRepository` directly to keep the app simple.
- Preparing for the later features (search, colours, reminders, sync) ahead of need.
- Custom visual design beyond the existing Material 3 theme.

## Decisions

### Structure

```
com.example.jotlist
  JotListApplication.kt     Hilt application class
  MainActivity.kt           Hilt entry point: theme + navigation host
  domain/model/             Note
  domain/repository/        NoteRepository (interface)
  data/                     NoteEntity, NoteDao, NoteDatabase, Clock, RoomNoteRepository
  di/                       DatabaseModule, RepositoryModule
  ui/JotListNavHost.kt      routes
  ui/list/                  NoteListScreen, NoteListViewModel
  ui/editor/                NoteEditorScreen, NoteEditorViewModel
```

### Domain layer

`Note` and the `NoteRepository` interface live in `domain`, which is plain Kotlin with no Android, Room or Hilt imports. `RoomNoteRepository` stays in `data` because it depends on Room; placing it in `domain` would make the domain depend on the database. `data` and `ui` depend on `domain`, never the reverse, and `ui` does not use `data` classes.

The Room table is a separate `NoteEntity`, which `RoomNoteRepository` converts to `Note`. A single shared class would be shorter but would put Room annotations in the domain.

### Tech stack

| Area | Choice | Version | Status |
|---|---|---|---|
| Language | Kotlin (built into AGP) | 2.2.10 | In project |
| Build | Gradle / Android Gradle Plugin | 9.6.0 / 9.5.3 | In project |
| Android versions | minSdk 24, target SDK 37, compile SDK 37.1 | - | In project |
| UI | Jetpack Compose with Material 3 | BOM 2026.12.00 | In project |
| Architecture | MVVM with a domain layer and repository | - | New |
| Screen state | Lifecycle ViewModel, StateFlow | 2.11.1 | Partly in project |
| Dependency injection | Hilt | 2.61 | New |
| Hilt with Compose | `androidx.hilt:hilt-lifecycle-viewmodel-compose` | 1.4.0 | New |
| Storage | Room | 2.8.5 | New |
| Code generation | KSP | 2.3.15 | New |
| Navigation | Navigation Compose | 2.10.2 | New |
| Async work | Kotlin coroutines and Flow | As resolved by the libraries above | New |
| Tests | JUnit 4, Compose UI test, Espresso, plus Room, Hilt and coroutines test libraries | - | Partly in project |

### Hilt 2.61 for dependency injection

Hilt is a project requirement. It also removes hand-written ViewModel factories and lets tests swap in a different database.

- `JotListApplication` is annotated `@HiltAndroidApp` and `MainActivity` `@AndroidEntryPoint`. ViewModels use `@HiltViewModel` and are obtained with `hiltViewModel()`, which also supplies the `SavedStateHandle` holding the route's note id.
- `DatabaseModule` provides the single `NoteDatabase`, its `NoteDao` and the clock used for `updatedAt`. `RepositoryModule` binds the `NoteRepository` interface to its Room implementation. Both are installed in `SingletonComponent`, so there is one database per process.
- The Hilt compiler runs through KSP, sharing the setup Room needs.
- Hilt has supported AGP 9 since 2.59, so older versions must not be used.
- `hiltViewModel()` comes from `hilt-lifecycle-viewmodel-compose` and not `hilt-navigation-compose`, because the app needs nothing specific to navigation from Hilt.

Creating the objects by hand in the application class would need fewer build dependencies, and Koin would avoid code generation. Hilt was requested, and it reports missing dependencies at build time where Koin by default finds them at runtime.

### Room 2.8.5 with KSP 2.3.15

Room is the requested storage library. Room 3 is available, but its new package and driver-based API bring no benefit to a single-table Android-only app, so the 2.8 line is used.

Room needs KSP to generate code. Google's AGP 9 guidance asks for KSP 2.3.6 or later, and 2.3.x versions are no longer tied to a specific Kotlin version. The separate `kotlin-android` plugin must not be added, because AGP 9 already provides Kotlin. kapt was rejected as the older, slower route.

### Data model

Table `notes`, defined by `NoteEntity`:

| Column | Type | Notes |
|---|---|---|
| `id` | Long | Auto-generated primary key |
| `title` | String | Trimmed, never blank |
| `description` | String | Empty string when not given |
| `updatedAt` | Long | Epoch milliseconds, set on add and update |

The list query sorts by `updatedAt DESC, id DESC`; the id breaks ties. The database starts at version 1 and its schema is exported to `app/schemas`, so later versions can test migrations. Destructive migration is not enabled, because it would silently erase notes.

### Automatic refresh through Flow

The DAO returns the list as a `Flow`, which Room re-emits after every write. `NoteListViewModel` exposes it as a `StateFlow` and the screen collects it with lifecycle awareness. Reloading manually after each action was rejected because every new write path would have to remember to do it.

List state distinguishes "loading" from "empty", so the "no notes yet" message does not flash at startup.

### List errors

A failed read becomes an `Error` list state, because there is no list to show. `retry()` starts a new read; the error stays visible until it succeeds. A failed delete is sent separately as a one-time event and shown in a snackbar, because making it a state would hide notes that are still fine. Without this handling, either failure would crash the app.

### One editor screen for add and edit

Add and edit share `NoteEditorScreen` and `NoteEditorViewModel`. An optional note id decides the heading, the button label (Save or Update) and whether the ViewModel inserts or updates. Two separate screens would duplicate the fields and validation.

- Draft text lives in `SavedStateHandle`, so it survives rotation and also the system killing the app in the background. The stored note is loaded into the draft only once, so rotation does not overwrite edits.
- The title check runs in the ViewModel when Save or Update is tapped. The button stays enabled so that tapping it can explain what is missing.
- A "saving" flag is set synchronously on the first valid tap and further taps are ignored, which prevents duplicate notes. The screen closes only after the write completes. If the write fails, the flag is cleared, the text is kept and a short message is shown.
- If the note to edit cannot be read, or no longer exists, an error with Try again replaces the fields. Showing empty fields could lead the user to overwrite the note.
- The editor's state is Compose state in the ViewModel, not a `StateFlow` as in the list, because text fields can lose characters when their text comes back late.

### Navigation Compose 2.10.2 with string routes

Routes are `notes`, `editor` and `editor?noteId={id}`. Type-safe routes would require the serialization plugin for a single Long argument. Hand-written state switching was rejected because it would need its own back handling and ViewModel scoping.

### Delete confirmation

The Edit and Delete options are icon buttons on each row, with content descriptions for screen readers. The id of the note awaiting confirmation is saved state on the list screen, so the dialog survives rotation. The dialog is a Material 3 `AlertDialog`; dismissing it is the same as Cancel.

### Backup disabled

Set `android:allowBackup="false"` and remove the two sample backup rule files and their manifest attributes. Excluding only the database through rules was considered, but the app stores nothing else worth backing up.

### Release optimization

Release builds optimize the whole app, which is the default. The template's `packageScope` limit was removed because it crashed the app at launch: the optimizer moved a Kotlin class away from a parent class that is only visible inside its own package. Debug builds and the automated tests are not optimized, so every release build must be tried on a device before it is published.

### Tests

- **DAO**: instrumented tests on an in-memory Room database.
- **ViewModels**: local JVM tests that call the constructor with a fake repository, without Hilt. This is why `NoteRepository` is an interface.
- **Screens**: Compose UI tests of composables that take state and callbacks, without Hilt.
- **Full flow**: `@HiltAndroidTest` tests that launch `MainActivity`, with `DatabaseModule` replaced by an in-memory database so tests never touch real notes. This needs a custom test runner that uses `HiltTestApplication`.
- Instrumented tests run on an emulator. The machine has emulators set up.

User-visible text goes in `strings.xml`, and tests read it from there.

## Risks / Trade-offs

- [KSP, Room, Hilt, AGP built-in Kotlin and the configuration cache may not work together at these exact versions; the combination has not been built here] → The first task group adds Room and Hilt in separate steps and builds after each, before any feature code. If it fails, move KSP within 2.3.6 or later, or Hilt within 2.59.1 or later.
- [Hilt adds a Gradle plugin and more generated code, so builds are slower] → Accepted; the effect is small in a one-module app.
- [With backup off, notes are lost if the phone is lost, reset or replaced, or the app is uninstalled] → Accepted for this version, since cloud backup is planned for later. Re-enabling it is a small manifest change.
- [Discarding unsaved text on back can lose typing] → Accepted to keep the app simple. A warning can be added later without structural change.
- [Release optimization could affect code generated by Room or Hilt] → The final checks run a release build variant, not only debug.
- [Sorting relies on the device clock, so changing the clock can misorder notes] → Accepted; no note content is affected.
