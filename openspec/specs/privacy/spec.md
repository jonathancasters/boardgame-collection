# privacy Specification

## Purpose

Tells friends in one look what the app keeps about them.

## Requirements

### Requirement: Say what is kept
The system SHALL tell the owner and friends, from the bottom of every page, what it keeps about them, what it uses that for, who sees it, and whom to ask to change or remove it. It is short and friendly, and it MUST name everything that the app keeps about a friend.

#### Scenario: Friend is curious
- **WHEN** a friend taps on privacy at the bottom of a game page
- **THEN** they read in one look what is kept, and that they can ask the owner to remove it

#### Scenario: Stranger
- **WHEN** somebody without an invite opens the app
- **THEN** they do not learn whose collection it is

### Requirement: Say what notifications need
The system SHALL tell who can turn on notifications that it keeps the address of their device for them, and that they travel encrypted through the maker of the browser.

#### Scenario: Before turning them on
- **WHEN** a friend who can turn on notifications opens the privacy note
- **THEN** it says what is kept for them
