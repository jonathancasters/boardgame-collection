# collection-import Specification

## Purpose

Fill the shelf with the games that the owner already keeps on BoardGameGeek.

## ADDED Requirements

### Requirement: See what is missing here
The system SHALL let the owner, and nobody else, ask for the games and expansions that a BoardGameGeek user owns, and show the ones that are not on the shelf. This changes nothing in the collection.

#### Scenario: First time
- **WHEN** the owner gives a name on BoardGameGeek with Azul and Heat, and only Azul is on the shelf
- **THEN** the list shows Heat, says that one game is on the shelf already, and the collection is unchanged

#### Scenario: Not owned any more
- **WHEN** a game is marked there as previously owned or wanted
- **THEN** it is not in the list

#### Scenario: Sold here
- **WHEN** the owner sold Catan here, and still owns it on BoardGameGeek
- **THEN** the list does not offer Catan, and says that it was sold

#### Scenario: Same name without a number
- **WHEN** Heat is on the shelf without a BGG number
- **THEN** the list says that it looks like the Heat on the shelf, and offers to give that one the number instead of adding a second Heat

#### Scenario: Unknown name
- **WHEN** BoardGameGeek does not know the name
- **THEN** the page says so, and the owner can correct it

### Requirement: Choose what to add
The system SHALL add only the games that the owner ticks. Nothing is ticked at first, and one button ticks everything.

#### Scenario: Two of three
- **WHEN** the owner ticks two of three games and adds them
- **THEN** those two are on the shelf as owned, with players, playtime, complexity and number, and the third stays in the list

#### Scenario: Second time
- **WHEN** the owner imports the same collection again
- **THEN** the games that were added are not offered again, and what the owner changed about them stays

#### Scenario: Played elsewhere before
- **WHEN** the owner adds a game that is in the play journal as a game of someone else
- **THEN** its plays and score move along to the shelf

### Requirement: Propose a main mechanic
The system SHALL propose a main mechanic for each game from what BoardGameGeek says about it, which the owner can change in the list. It MUST NOT add a game without one.

#### Scenario: Clear case
- **WHEN** BoardGameGeek lists worker placement and dice for a game
- **THEN** the list proposes worker placement

#### Scenario: Nothing fits
- **WHEN** no mechanic fits, and the owner ticks that game without choosing one
- **THEN** the other ticked games are added, and the list asks for a mechanic for this one

### Requirement: Put expansions with their base game
The system SHALL add an expansion to its base game, and MUST NOT add one without a base game.

#### Scenario: Base game in the same list
- **WHEN** the owner ticks Heat and its expansion
- **THEN** the expansion is on the page of Heat

#### Scenario: Base game missing
- **WHEN** the base game is neither on the shelf nor ticked
- **THEN** the expansion is not added, and the list says which base game it needs

#### Scenario: Fits several
- **WHEN** an expansion fits two games on the shelf
- **THEN** the owner chooses which one

### Requirement: Wait for BoardGameGeek
The system SHALL show that it is waiting while BoardGameGeek prepares the collection, and let the owner leave the page and come back. When BoardGameGeek does not answer, the page says so, and everything else keeps working.

#### Scenario: Large collection
- **WHEN** the collection takes two minutes, and the owner looks at the shelf in the meantime
- **THEN** the list is ready when they come back

#### Scenario: Stops halfway
- **WHEN** BoardGameGeek goes away halfway
- **THEN** the page says so, nothing was added, and the owner can try again

### Requirement: Stay out of the way
The system SHALL offer the import on the page to add a game and on an empty shelf, and only when the app can use BoardGameGeek.

#### Scenario: Without BoardGameGeek
- **WHEN** the app has no token of BoardGameGeek
- **THEN** the owner sees nothing about importing
