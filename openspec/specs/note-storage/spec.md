# note-storage Specification

## Purpose

Keeps a person's notes safely on their own phone, available at any time without an internet connection or an account.

## Requirements

### Requirement: Notes persist on the device
The system SHALL keep saved notes on the device until the user deletes them, including after the app is closed or the device is restarted.

#### Scenario: App is closed and reopened
- **WHEN** the user saves notes, fully closes the app, and opens it again
- **THEN** all saved notes appear with the same titles, descriptions and order

#### Scenario: Deleted notes stay deleted
- **WHEN** the user deletes a note, fully closes the app, and opens it again
- **THEN** the deleted note does not appear

### Requirement: Works offline
The system SHALL provide listing, adding, editing and deleting notes without a network connection.

#### Scenario: Airplane mode
- **WHEN** the device has no network connection
- **THEN** the user can list, add, edit and delete notes as normal

### Requirement: No account needed
The system SHALL let the user use every feature without signing in or creating an account.

#### Scenario: First launch
- **WHEN** the user opens the app for the first time after installing it
- **THEN** the note list opens directly, with no login or sign-up step

### Requirement: Notes are not copied to the cloud
The system SHALL NOT send notes off the device, and SHALL opt out of the operating system's automatic cloud backup.

#### Scenario: Device cloud backup is on
- **WHEN** the device's cloud backup runs
- **THEN** JotList's notes are not included in it
