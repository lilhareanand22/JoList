# JotList

JotList is a simple way to write things down and find them again. Give your note a title, add a description, and save it. It appears in your list straight away.

Use it for shopping lists, study points, meeting notes, or ideas you don't want to forget. There are no complicated menus, just your notes.

## Screenshots

| Note list | Add note | Edit note |
|:---:|:---:|:---:|
| <img src="docs/screenshots/note-list.png" width="250" alt="List of four notes, each with Edit and Delete buttons"> | <img src="docs/screenshots/add-note.png" width="250" alt="Add note screen with title, description and Save button"> | <img src="docs/screenshots/edit-note.png" width="250" alt="Edit note screen filled in, with Update button"> |

| Delete confirmation | No notes yet |
|:---:|:---:|
| <img src="docs/screenshots/delete-note.png" width="250" alt="Dialog asking Delete this note, with Cancel and Delete"> | <img src="docs/screenshots/empty.png" width="250" alt="Empty list with an Add button"> |

## Features

- Add a note with a title and a description
- See all your notes in one list, most recently changed first
- Open any note and update it
- Delete a note after confirming
- A title is required, so the list has no blank entries
- Clear messages if notes can't be loaded, saved or deleted
- Notes stay on the phone and work offline, with no login
- Light and dark theme, following the phone's setting

Android's cloud backup is turned off, so notes are lost if the app is uninstalled or the phone is reset.

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose with Material 3 (BOM 2026.12.00) |
| Architecture | MVVM with domain, data and UI layers |
| Dependency injection | Hilt 2.61 |
| Storage | Room 2.8.5 |
| Code generation | KSP 2.3.15 |
| Navigation | Navigation Compose 2.10.2 |
| Async | Kotlin coroutines and Flow |
| Testing | JUnit 4, Compose UI test, Hilt and coroutines test libraries |
| Build | Gradle 9.6.0, Android Gradle Plugin 9.5.3 |
| Android versions | Android 7.0 (API 24) and up; targets API 37, compiles against 37.1 |

## Architecture

```
Screen → ViewModel → NoteRepository (interface) → RoomNoteRepository → Room
```

```
app/src/main/java/com/example/jotlist/
  domain/    Note model and NoteRepository interface, no Android or Room code
  data/      Room table, DAO, database and repository implementation
  di/        Hilt modules
  ui/        list screen, add/edit screen, navigation and theme
```

ViewModels use the repository directly. There are no use case classes, to keep the app simple.

## Getting started

You need Android Studio with the Android 37.1 SDK platform. The Gradle build runs on JDK 25.

Build the debug app:

```bash
./gradlew :app:assembleDebug
```

Install it on a connected phone or emulator:

```bash
./gradlew :app:installDebug
```

## Tests

Unit tests (21):

```bash
./gradlew :app:testDebugUnitTest
```

Tests on a phone or emulator (37):

```bash
./gradlew :app:connectedDebugAndroidTest
```

The device tests may uninstall JotList when they finish, which deletes its notes. Use an emulator or a device with no notes you want to keep.

Only release builds go through code optimization, so try a release build on a device before publishing it.

## Specs

What the app does is described in [note management](openspec/specs/note-management/spec.md) and [note storage](openspec/specs/note-storage/spec.md).

## Possible later additions

Search, note colours, reminders and cloud backup.
