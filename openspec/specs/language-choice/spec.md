# language-choice Specification

## Purpose

Lets everyone use the app comfortably in English or Dutch, without having to set it up first.

## Requirements

### Requirement: Offer English and Dutch
The system SHALL show every menu, button, message and error in the chosen language, for the owner, friends and visitors.

#### Scenario: Dutch error
- **WHEN** a visitor using Dutch pastes an invalid invite link
- **THEN** the page and the error message are both in Dutch

### Requirement: Start in Dutch, unless the phone is in English
The system SHALL use English when a new person's phone or browser prefers English, and Dutch in all other cases.

#### Scenario: English phone
- **WHEN** a friend with an English phone opens their invite link for the first time
- **THEN** the page is in English

#### Scenario: Other language
- **WHEN** a visitor with a French phone opens the app
- **THEN** the page is in Dutch

### Requirement: Switch language
The system SHALL let everyone switch language from any page, including the login and invite pages, and stay on that page.

#### Scenario: Switch on a game page
- **WHEN** a friend switches to English on a game page
- **THEN** the same game page is shown in English

### Requirement: Remember the choice
The system SHALL remember the choice of the owner and each friend on all their devices, and a visitor's choice on that device.

#### Scenario: Second phone
- **WHEN** a friend chose English and signs in on another phone
- **THEN** the app is in English there too

### Requirement: Follow local number and date formats
The system SHALL show dates and numbers in the format of the chosen language.

#### Scenario: Complexity
- **WHEN** a game has complexity 2.5
- **THEN** Dutch shows 2,5 and English shows 2.5

### Requirement: Keep people's own words
The system SHALL show names, comments and BGG data exactly as they were entered or supplied.

#### Scenario: Game name
- **WHEN** a game was added with an English name and a friend uses Dutch
- **THEN** the English name is shown
