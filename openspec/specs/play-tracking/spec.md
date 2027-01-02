# play-tracking Specification

## Purpose

Records how often and with whom games are played, so the owner can see which games are used and what people enjoy.

## Requirements

### Requirement: Log a play
The system SHALL let the owner log plays of a base game with a date, which is today unless changed, and a number of plays from 1 to 20.

#### Scenario: Played today
- **WHEN** the owner taps "Played today" on a game page
- **THEN** they are asked who played and which expansions were used, and after saving, the play count goes up by one, last played shows today, and the owner can undo it

#### Scenario: Accidental double tap
- **WHEN** the owner taps save twice in quick succession
- **THEN** one play is logged

#### Scenario: Two groups in one day
- **WHEN** the owner logs a play with family and another with friends on the same date
- **THEN** both are kept, each with its own players

### Requirement: Start counting on 1 January 2027
The system SHALL refuse plays before 1 January 2027 and plays in the future.

#### Scenario: Before the start
- **WHEN** the owner opens a game page on 31 December 2026
- **THEN** instead of "Played today" it says that counting starts on 1 January 2027

#### Scenario: Add an older play
- **WHEN** on 10 January 2027 the owner logs a play for 3 January 2027
- **THEN** it is stored with 3 January as its date

#### Scenario: Future date
- **WHEN** the owner picks a date after today
- **THEN** it is refused

### Requirement: Record expansions
The system SHALL let the owner choose which expansions of that game were used. Each play MUST count once for the base game and once for each expansion used.

#### Scenario: Two plays with an expansion
- **WHEN** the owner logs 2 plays with one expansion
- **THEN** the base game count and the expansion count both go up by two

### Requirement: Record players optionally
The system SHALL let the owner choose who played from the people list, including themselves, and show the most recent players first. A play without players MUST be accepted.

#### Scenario: Skip players
- **WHEN** the owner saves a play without choosing anyone
- **THEN** the play is stored

### Requirement: Show the game on the table
The system SHALL let the owner optionally add one photo to a play, and replace or remove it later. The owner and friends see the photos on the game page, newest first. Location and other hidden data MUST be removed from a photo.

#### Scenario: Photo of the table
- **WHEN** the owner logs a play with a photo
- **THEN** friends see that photo on the game page

#### Scenario: Photo with a location
- **WHEN** the owner adds a photo in which the phone stored where it was taken
- **THEN** the photo that friends receive no longer holds that location

#### Scenario: Not a photo
- **WHEN** the owner adds a file that is not a photo
- **THEN** the play is not saved, the form explains why, and the other values are kept

### Requirement: See and correct plays
The system SHALL show the owner, on the game page, each logged play with date, number, expansions and players, newest first, and let only the owner edit or delete it.

#### Scenario: Delete a mistake
- **WHEN** the owner deletes a record of 2 plays
- **THEN** it leaves the list and the play count goes down by two

### Requirement: Show play information
The system SHALL show the play count and last played date to the owner and friends. Friends also see how often they joined a game themselves, and who won. Who else played MUST be shown to the owner only, and to who played along.

#### Scenario: Friend views a game
- **WHEN** a friend opens a game page
- **THEN** they see the play count, the last played date and who won, but not who else played

#### Scenario: Friend joined
- **WHEN** a friend who was a player in 2 of 5 plays opens that game
- **THEN** they see that it was played 5 times and that they joined 2 times
