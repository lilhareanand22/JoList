# note-management Specification

## Purpose

Lets a person write down notes with a title and description, see them all in one list, change them, and remove the ones they no longer need.

## Requirements

### Requirement: Note list
The system SHALL show all saved notes in one list as the first screen of the app, displaying each note's title and, when present, its description.

#### Scenario: Notes exist
- **WHEN** the user opens the app and notes have been saved
- **THEN** every saved note appears in the list with its title
- **AND** notes that have a description show it, shortened if it is long

#### Scenario: No notes yet
- **WHEN** the user opens the app and no notes are saved
- **THEN** the list screen shows a message saying there are no notes yet
- **AND** the Add button is available

### Requirement: Note list order
The system SHALL order the list by when each note was last added or updated, most recent first.

#### Scenario: New note goes to the top
- **WHEN** the user saves a new note while other notes exist
- **THEN** the new note is first in the list

#### Scenario: Updated note goes to the top
- **WHEN** the user updates a note that is not first in the list
- **THEN** that note becomes first in the list

### Requirement: Automatic list refresh
The system SHALL show the result of adding, updating or deleting a note in the list without any refresh action by the user.

#### Scenario: List reflects a change
- **WHEN** the user adds, updates or deletes a note
- **THEN** the list shows the change as soon as the user is back on it

### Requirement: Add a note
The system SHALL let the user create a note from the list's Add button, using a screen with a title field, a description field and a Save button.

#### Scenario: Save a note with title and description
- **WHEN** the user taps Add, enters a title and a description, and taps Save
- **THEN** the note is saved
- **AND** the user returns to the list, where the note appears

#### Scenario: Save a note without a description
- **WHEN** the user enters a title, leaves the description empty, and taps Save
- **THEN** the note is saved with an empty description

#### Scenario: Save is tapped repeatedly
- **WHEN** the user taps Save several times in quick succession
- **THEN** only one note is created

### Requirement: Edit a note
The system SHALL let the user open any note from the list and change it, using a screen with the same fields filled with the note's current content and an Update button.

#### Scenario: Open a note for editing
- **WHEN** the user taps a note or its Edit option
- **THEN** the edit screen opens with that note's title and description already filled in

#### Scenario: Update a note
- **WHEN** the user changes the title or description and taps Update
- **THEN** the existing note is changed and no additional note is created
- **AND** the user returns to the list, where the new content appears

### Requirement: Title is required
The system SHALL NOT save or update a note whose title is empty or contains only whitespace, and SHALL tell the user that a title is required.

#### Scenario: Saving without a title
- **WHEN** the user taps Save or Update while the title is empty or only spaces
- **THEN** nothing is saved
- **AND** the user stays on the screen with their text kept and a message at the title field saying a title is required

#### Scenario: Correcting the title
- **WHEN** the message is showing and the user enters a title with visible characters
- **THEN** the message disappears and the note can be saved

#### Scenario: Spaces around a title
- **WHEN** the user saves a title that has spaces before or after the text
- **THEN** the title is saved without those surrounding spaces

### Requirement: Leaving without saving
The system SHALL discard unsaved input when the user leaves the add or edit screen without tapping Save or Update.

#### Scenario: Back from the add screen
- **WHEN** the user enters text on the add screen and goes back
- **THEN** no note is created

#### Scenario: Back from the edit screen
- **WHEN** the user changes text on the edit screen and goes back
- **THEN** the note keeps its previous content

### Requirement: Input survives screen rotation
The system SHALL keep text entered on the add or edit screen when the device is rotated.

#### Scenario: Rotating while typing
- **WHEN** the user has unsaved text on the add or edit screen and rotates the device
- **THEN** the same text is still in the fields

### Requirement: Delete a note with confirmation
The system SHALL ask "Delete this note?" with Cancel and Delete buttons when the user chooses a note's Delete option, and SHALL remove the note only after the user confirms.

#### Scenario: Confirm deletion
- **WHEN** the user chooses Delete on a note and taps Delete in the confirmation
- **THEN** that note is permanently removed and disappears from the list
- **AND** all other notes are unchanged

#### Scenario: Cancel deletion
- **WHEN** the user chooses Delete on a note and taps Cancel or dismisses the confirmation
- **THEN** the note stays in the list unchanged

### Requirement: Notes cannot be loaded
The system SHALL show an error message with a Try again button in place of the list when saved notes cannot be read, and SHALL NOT present this as having no notes.

#### Scenario: Reading notes fails
- **WHEN** the user opens the list and the saved notes cannot be read
- **THEN** the screen says the notes could not be loaded and shows a Try again button
- **AND** the "no notes yet" message is not shown

#### Scenario: Trying again succeeds
- **WHEN** the user taps Try again and the notes can now be read
- **THEN** the list is shown

#### Scenario: Trying again fails
- **WHEN** the user taps Try again and the notes still cannot be read
- **THEN** the error message and Try again button stay on screen

### Requirement: Failed deletion is reported
The system SHALL keep the list on screen and show a short message when a confirmed deletion fails.

#### Scenario: Deleting fails
- **WHEN** the user confirms deleting a note and the deletion fails
- **THEN** the note stays in the list
- **AND** a short message says the note could not be deleted

### Requirement: Failed save is reported
The system SHALL stay on the add or edit screen with the user's text kept, and show a short message, when a note cannot be saved.

#### Scenario: Saving fails
- **WHEN** the user taps Save or Update with a valid title and the note cannot be stored
- **THEN** the screen stays open with the same text and a short message says the note could not be saved
- **AND** the user can tap Save or Update again

### Requirement: Note cannot be opened
The system SHALL show an error message with a Try again button in place of the edit fields when the chosen note cannot be read, so that empty fields never replace its content.

#### Scenario: Reading the note fails
- **WHEN** the user opens a note for editing and it cannot be read
- **THEN** the screen says the note could not be loaded and shows a Try again button
- **AND** the title field, description field and Update button are not shown
