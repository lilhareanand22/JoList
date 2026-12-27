# Proposal

## Why

People want a quick place to write down shopping lists, study points, meeting notes and ideas, and to find them again without working through complicated menus. JotList is currently only the Android Studio starter screen ("Hello Android!"), so this change delivers the first usable version of the app.

## What Changes

- Replace the starter screen with a list of all notes, with an Add button and Edit and Delete options on each note.
- Add a screen to create a note, with a title field, a description field and a Save button.
- Add a screen to edit a note, using the same fields already filled in and an Update button.
- Ask "Delete this note?" with Cancel and Delete buttons before removing a note.
- Require a title, so the list never has blank entries. The description is optional.
- Refresh the list automatically after a note is added, updated or deleted.
- Store notes on the phone, so they survive closing the app and work with no internet and no login.
- Turn off Android's automatic app backup, which the starter project enables, so notes are not copied to the cloud.

### Assumptions

The request did not specify these details. They are written into the specs and can be changed on review:

- The list shows the most recently added or updated note first.
- A title made only of spaces counts as missing.
- Tapping a note opens it for editing, the same as its Edit option.
- Leaving the add or edit screen without saving discards the changes without a warning.
- A deleted note cannot be recovered.

### Out of scope

Search, note colours, reminders, and cloud backup or sync are left for later versions.

## Capabilities

### New Capabilities

- `note-management`: Listing, adding, editing and deleting notes, including title validation and delete confirmation.
- `note-storage`: Keeping notes on the device across restarts, offline, without an account and without cloud copies.

### Modified Capabilities

None.

## Impact

- **Code**: `MainActivity.kt` is reworked. New domain, data, list and editor code is added under `com.example.jotlist`. The existing theme is reused.
- **Dependencies**: Adds Room, Hilt (dependency injection), KSP (the code generator both use), Navigation Compose, Lifecycle ViewModel for Compose, and the Hilt and coroutines test libraries.
- **Manifest**: Registers an application class and disables app backup. No permissions are added.
- **Data**: Introduces the app's first database. There is no existing data to migrate.
