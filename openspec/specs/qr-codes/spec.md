# qr-codes Specification

## Purpose

Connects the physical boxes and closet to the app, so people can open the right page by pointing their phone at a code.

## Requirements

### Requirement: Code per game
The system SHALL give each base game a permanent QR code that opens its page.

#### Scenario: Scan as a friend
- **WHEN** a signed-in friend scans the code in a box on a phone with a 375 by 667 screen
- **THEN** that game's page opens with the rating buttons visible without scrolling

#### Scenario: Game is renamed
- **WHEN** the owner renames a game after printing its code
- **THEN** the printed code still opens that game

### Requirement: Code for the collection
The system SHALL offer one QR code that opens the full collection.

#### Scenario: Scan the closet
- **WHEN** a signed-in friend scans the closet code
- **THEN** the collection list opens

### Requirement: Scan without being signed in
The system SHALL show people who are not signed in only the invite page, and take them to the scanned page once they have signed in.

#### Scenario: Unknown visitor
- **WHEN** a visitor scans a code
- **THEN** they see the invite page, without the name of the game

#### Scenario: Friend in another browser
- **WHEN** a friend who is not signed in there scans a code and pastes their link
- **THEN** the scanned game opens

### Requirement: Print labels
The system SHALL let the owner choose games and print their codes with the game name on A4 paper.

#### Scenario: Print a selection
- **WHEN** the owner selects 12 games and prints
- **THEN** each label shows a scannable code and the name of the game

### Requirement: Print only lasting addresses
The system SHALL refuse to print codes while the app has no public web address, because those codes would stop working.

#### Scenario: App runs on a laptop
- **WHEN** the owner opens the print page before the app is online
- **THEN** printing is blocked with an explanation
