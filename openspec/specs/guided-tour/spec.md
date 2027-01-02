# guided-tour Specification

## Purpose

Helps a friend who opens the app for the first time to find their way in half a minute.

## Requirements

### Requirement: Invite new friends to a tour
The system SHALL offer a friend a tour on the shelf until they finish or decline it. It MUST NOT keep anyone from the games.

#### Scenario: First visit
- **WHEN** a friend signs in for the first time
- **THEN** the shelf shows the games and an invitation to take the tour

#### Scenario: No thanks
- **WHEN** a friend declines the tour
- **THEN** the invitation is gone on all their devices

### Requirement: Be shown around by the owner
The system SHALL let the owner show friends around in person: each step shows a picture of the owner who explains it in a speech balloon, in the first person and with the owner's first name.

#### Scenario: Meet the guide
- **WHEN** a friend starts the tour
- **THEN** the owner introduces themselves in the first balloon

### Requirement: Learn by trying
The system SHALL explain in the tour what stands on the shelf, how to rate a game, how to scan a box and how to keep the app at hand. Friends can try giving a score there, and that score MUST NOT be stored.

#### Scenario: Try a score
- **WHEN** a friend taps 9 in the tour
- **THEN** they see a reaction, and no rating is stored

### Requirement: Take the tour again
The system SHALL let the owner and friends open the tour from every page.

#### Scenario: Later
- **WHEN** a friend who finished the tour opens it again
- **THEN** they can go through it, and no invitation returns

### Requirement: Learn where the winners are
The system SHALL tell in the tour where friends find who won: on the page of a game, on the list of a game night and in the statistics.

#### Scenario: Who won
- **WHEN** a friend taps one of these three in the tour
- **THEN** the owner says what they find there
