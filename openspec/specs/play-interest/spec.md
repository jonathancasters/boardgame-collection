# play-interest Specification

## Purpose

Let friends tell which games they would like to play, so that those come to the table sooner.

## Requirements

### Requirement: Ask for a game
The system SHALL let everyone mark base games on the shelf that they want to play, and undo that. They find their own marked games back with their statistics.

#### Scenario: I want to play this
- **WHEN** Anna marks Root
- **THEN** the page of Root and her statistics say that she wants to play it

#### Scenario: Changed her mind
- **WHEN** Anna undoes it
- **THEN** nothing says any more that she wants to play Root

### Requirement: Stop when it is played
The system SHALL end a mark when a play of that game with that person is logged, on the day of the mark or later. A play that was logged without players was played by the owner.

#### Scenario: Played together
- **WHEN** Anna and Bram want to play Root, and the owner logs a play of it with Anna
- **THEN** Root is no longer marked for Anna, and still for Bram

#### Scenario: An older play
- **WHEN** Anna marks Root today, and the owner then logs a play with her from last week
- **THEN** Root stays marked

#### Scenario: Once more
- **WHEN** Anna played Root and marks it again
- **THEN** it is marked again

### Requirement: Tell only the owner who asked
The system SHALL show the owner who wants to play which game, on its page and before asking for suggestions. Friends see only what they marked themselves.

#### Scenario: Owner looks
- **WHEN** Anna and Bram marked Root
- **THEN** the owner sees both names with Root

#### Scenario: Friend looks
- **WHEN** Anna marked Root, and Bram opens it
- **THEN** he does not see that somebody marked it
