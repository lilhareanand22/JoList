# Tasks

## 1. Build setup

- [x] 1.1 Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` on the untouched starter project and confirm it passes, as a baseline
- [x] 1.2 Add KSP 2.3.15 and Room 2.8.5 (`room-runtime`, `room-ktx`, `room-compiler` via `ksp`, `room-testing` for instrumented tests) to `gradle/libs.versions.toml` and the build files, without adding the `kotlin-android` plugin, and set the Room schema export folder to `app/schemas`; verify `:app:assembleDebug` succeeds with the configuration cache on
- [x] 1.3 Add the Hilt 2.61 Gradle plugin, `hilt-android`, `hilt-compiler` via `ksp`, and `hilt-lifecycle-viewmodel-compose` 1.4.0; create `JotListApplication` with `@HiltAndroidApp`, register it in the manifest, and annotate `MainActivity` with `@AndroidEntryPoint`; verify `:app:assembleDebug` succeeds with the configuration cache on and the starter screen still launches on an emulator
- [x] 1.4 Add `hilt-android-testing` and `hilt-compiler` via `kspAndroidTest`, create a test runner that uses `HiltTestApplication`, and set it as `testInstrumentationRunner`; verify the existing example instrumented test passes with it
- [x] 1.5 Add `navigation-compose` 2.10.2, `lifecycle-viewmodel-compose` and `lifecycle-runtime-compose` (same version as the existing lifecycle entry), the Material icons needed for Add, Edit, Delete and Back (as vector drawables or the core icons library), and `kotlinx-coroutines-test` matching the resolved coroutines version; verify `:app:assembleDebug` and `:app:testDebugUnitTest` succeed

## 2. Note storage

- [x] 2.1 Create the `NoteEntity` table class, `NoteDao` (observe all sorted by `updatedAt DESC, id DESC`, get by id, insert, update, delete by id) and `NoteDatabase` version 1; verify the build generates `app/schemas/.../1.json`
- [x] 2.2 Write instrumented `NoteDaoTest` on an in-memory database covering insert, update without creating a second row, delete leaving other notes unchanged, sort order including ties, and the list flow re-emitting after each write; verify it passes on an emulator
- [x] 2.3 Create the plain `Note` model and `NoteRepository` interface in `domain`, and `RoomNoteRepository` in `data`, which converts `NoteEntity` to `Note` and sets `updatedAt` on add and update; verify with a test using a controllable clock
- [x] 2.4 Create the Hilt `DatabaseModule` (single database, DAO, clock) and `RepositoryModule` (binds `NoteRepository`), plus a test module that replaces `DatabaseModule` with an in-memory database; verify with a `@HiltAndroidTest` that an injected repository saves and returns a note
- [x] 2.5 Write an instrumented test that a note written to a file-based database is still there after closing and reopening it; verify it passes on an emulator
- [x] 2.6 Set `android:allowBackup="false"` and remove `backup_rules.xml`, `data_extraction_rules.xml` and their manifest attributes; verify the merged debug manifest shows backup off and no `INTERNET` permission

## 3. Note list screen

- [x] 3.1 Create `NoteListViewModel` as a `@HiltViewModel` with loading, empty, content and error states, a retry action, and a delete action that reports failures as one-time events; verify with unit tests using a fake repository
- [x] 3.2 Create `NoteListScreen` with an Add button, rows showing the title and a shortened description, Edit and Delete icon buttons with content descriptions, the "no notes yet" message, and the load error message with a Try again button, with all text in `strings.xml`; verify with Compose UI tests for the empty, filled and error lists, for Try again, and for tapping a row or its Edit button
- [x] 3.3 Add the "Delete this note?" dialog with Cancel and Delete, keeping the pending note id across rotation, and a snackbar when a delete fails; verify with UI tests that Delete removes only that note, that Cancel and dismissing keep it, that the dialog survives activity recreation, and that a failed delete shows the message and keeps the note

## 4. Add and edit screen

- [x] 4.1 Create `NoteEditorViewModel` as a `@HiltViewModel` with the draft in `SavedStateHandle`, one-time loading of an existing note, title trimming and validation, insert or update, protection against repeated taps, and write-failure handling; verify with unit tests for each of these, including blank and whitespace-only titles
- [x] 4.2 Create `NoteEditorScreen` with title and description fields, a Save or Update button, a title error message that clears on valid input, a back button, and scrolling so fields stay reachable with the keyboard open; verify with UI tests for add mode, prefilled edit mode, and the title error appearing and clearing

## 5. Connect the screens

- [x] 5.1 Create `JotListNavHost` with the `notes` and `editor` routes, obtaining ViewModels with `hiltViewModel()`, use it in `MainActivity`, and remove the `Greeting` starter code and the two example tests; verify the app launches directly to the note list on an emulator
- [x] 5.2 Write an end-to-end `@HiltAndroidTest` UI test on the in-memory database that adds a note, sees it in the list, edits it, sees the new content at the top, and deletes it; verify it passes on an emulator
- [x] 5.3 Add UI tests that going back from the add and edit screens saves nothing, and that typed text survives activity recreation; verify they pass on an emulator

## 6. Integration checks

- [x] 6.1 Run `./gradlew :app:lintDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest` and confirm all pass with no new lint errors
- [x] 6.2 On an emulator in airplane mode, add, edit and delete notes, then force-stop and reopen the app; confirm the remaining notes, their content and their order are unchanged
- [x] 6.3 Build the release variant, sign the APK with the local debug key for testing only, install it, and confirm adding, editing and deleting work with code optimization on
