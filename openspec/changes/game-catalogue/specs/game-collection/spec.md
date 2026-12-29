# Spec Delta

## Purpose

Keeps one reliable list of the owned games and expansions, described in a way that makes them easy to find and compare.

## ADDED Requirements

### Requirement: Add a game by hand
The system SHALL let the owner add a game with a name and one main mechanic. Player count, playtime, weight, BGG number and tags are optional.

#### Scenario: Add with the minimum
- **WHEN** the owner saves a game with a name and a main mechanic
- **THEN** the game appears in the collection as owned

#### Scenario: Missing main mechanic
- **WHEN** the owner saves a game without a main mechanic
- **THEN** the game is not saved and the form asks for one

### Requirement: Check entered values
The system SHALL accept a weight from 1 to 5, and refuse a minimum player count above the maximum and a playtime below 1 minute.

#### Scenario: Players the wrong way round
- **WHEN** the owner enters 5 to 2 players
- **THEN** the game is not saved, the form explains why, and the other values are kept

### Requirement: Prevent duplicate BGG numbers
The system SHALL refuse a second game with the same BGG number.

#### Scenario: Same number twice
- **WHEN** the owner saves a game with a BGG number that already exists
- **THEN** the game is not saved and the form links to the existing one

### Requirement: Link to BGG
The system SHALL show a link to the BoardGameGeek page of every game that has a BGG number.

#### Scenario: Game with a number
- **WHEN** a friend opens a game with a BGG number
- **THEN** the page links to that game on BoardGameGeek

### Requirement: Show weight as a band
The system SHALL show the exact weight with its band: under 2 is light, from 2 up to and including 3 is medium, and above 3 is heavy.

#### Scenario: Boundary value
- **WHEN** a game has weight 3.0
- **THEN** it is shown as 3.0, medium

#### Scenario: No weight known
- **WHEN** a game has no weight
- **THEN** it is shown as unknown

### Requirement: Manage mechanics and tags
The system SHALL let the owner add and rename main mechanics and "good for" tags, and MUST refuse to delete one that is in use.

#### Scenario: Delete a mechanic in use
- **WHEN** the owner deletes a mechanic that a game uses
- **THEN** it is kept and the owner sees how many games use it

### Requirement: Name mechanics and tags in both languages
The system SHALL let the owner give each mechanic and tag an English and a Dutch name, and MUST show the available name when the other is missing.

#### Scenario: Only one name filled in
- **WHEN** a tag has only a Dutch name and someone uses the app in English
- **THEN** the Dutch name is shown

### Requirement: Link expansions to a base game
The system SHALL let the owner add an expansion, by name only if they wish, to a base game. Expansions appear on the base game page and MUST NOT count in collection totals.

#### Scenario: Expansion in totals
- **WHEN** the collection holds one base game with two expansions
- **THEN** the total shows one game

#### Scenario: Expansion of an expansion
- **WHEN** the owner tries to add an expansion to an expansion
- **THEN** it is not saved

### Requirement: Track ownership status
The system SHALL let the owner mark a game as owned, for sale or sold. Totals count owned and for-sale games. Selling a base game MUST also mark its expansions as sold unless the owner chooses otherwise.

#### Scenario: Sell a game
- **WHEN** the owner marks a game as sold
- **THEN** it leaves the default list, and the owner can still find it by filtering on sold

### Requirement: Hide sale plans from friends
The system SHALL show friends a for-sale game as an ordinary owned game, and show for a sold game only that it is no longer in the collection.

#### Scenario: For sale
- **WHEN** a friend opens a game that is for sale
- **THEN** nothing on the page says it is for sale

#### Scenario: Sold
- **WHEN** a friend opens the address of a sold game
- **THEN** they see that it is no longer in the collection

### Requirement: Delete a mistake
The system SHALL let the owner delete a game only while it has no ratings, plays or expansions.

#### Scenario: Game in use
- **WHEN** the owner tries to delete a game with an expansion
- **THEN** it is kept and the owner is offered to mark it as sold

### Requirement: Search and filter the collection
The system SHALL let the owner and friends search by name and filter by main mechanic, weight band, player count and tags. The list shows base games, sorted by name.

#### Scenario: Combine filters
- **WHEN** a friend filters on 4 players and medium weight
- **THEN** only medium games that support 4 players are listed

#### Scenario: Search for an expansion
- **WHEN** a friend searches for the name of an expansion
- **THEN** its base game is listed

#### Scenario: Several tags
- **WHEN** a friend chooses two tags
- **THEN** only games with both tags are listed

#### Scenario: Unknown value
- **WHEN** a game has no player count and a friend filters on 4 players
- **THEN** that game is not listed

#### Scenario: Nothing found
- **WHEN** no game matches the filters
- **THEN** a message says so and offers to clear the filters
