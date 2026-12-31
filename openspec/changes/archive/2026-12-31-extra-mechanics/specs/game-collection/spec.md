# Spec Delta

## ADDED Requirements

### Requirement: Add extra mechanics
The system SHALL let the owner give a game or expansion up to three extra mechanics next to its main one, and show them to everyone on the page of the game. The main mechanic stays the only one that counts in statistics. A mechanic that is an extra one of a game is in use, so it cannot be deleted.

#### Scenario: More than one thing
- **WHEN** the owner gives Everdell, a worker placement game, drafting as an extra mechanic
- **THEN** its page shows worker placement as the main mechanic, and drafting as an extra one

#### Scenario: Too many
- **WHEN** the owner chooses four extra mechanics
- **THEN** the game is not saved, the form explains why, and what was chosen is kept

#### Scenario: The same twice
- **WHEN** the owner chooses drafting as the main and as an extra mechanic
- **THEN** the game has drafting as its main mechanic only

#### Scenario: Delete an extra mechanic
- **WHEN** the owner deletes a mechanic that is only used as an extra one
- **THEN** it is kept and the owner sees how many games use it

#### Scenario: Change something else
- **WHEN** the owner corrects the name of a game with three extra mechanics
- **THEN** the game still has all three

#### Scenario: Count the main mechanic
- **WHEN** the only game is a worker placement game with drafting as an extra mechanic
- **THEN** the statistics count worker placement once, and do not count drafting

## MODIFIED Requirements

### Requirement: Search and filter the collection
The system SHALL let the owner and friends search by name and filter by mechanic, complexity level, player count and tags. The list shows base games. A game is found by its main mechanic and by its extra ones.

#### Scenario: Combine filters
- **WHEN** a friend filters on 4 players and normal complexity
- **THEN** only normal games that support 4 players are listed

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

#### Scenario: Drafting too
- **WHEN** Everdell has worker placement as its main mechanic and drafting as an extra one, and a friend filters on drafting
- **THEN** Everdell is listed
