# game-lookup Specification

## Purpose

Save the owner typing with what BoardGameGeek knows about a game, and show the real boxes on the shelf.

## Requirements

### Requirement: Look a game up
The system SHALL let the owner search BoardGameGeek by name when adding or changing a game or an expansion. The best known come first, with their year and player count. The address of a game on BoardGameGeek works too.

#### Scenario: Well-known game
- **WHEN** the owner searches "azul" while adding a game
- **THEN** Azul from 2017 comes first, above less known games with that word in their name

#### Scenario: Address instead of a name
- **WHEN** the owner pastes the address of Heat on BoardGameGeek
- **THEN** only Heat is found

#### Scenario: Expansion
- **WHEN** the owner searches "azul" while adding an expansion
- **THEN** only expansions are found

#### Scenario: Already on the shelf
- **WHEN** the owner finds a game that is on the shelf
- **THEN** the result says so and leads to that game

#### Scenario: Nothing found
- **WHEN** BoardGameGeek knows no game with that name
- **THEN** the page says so, and the owner can still fill everything in

#### Scenario: BoardGameGeek does not answer
- **WHEN** BoardGameGeek is away during a search
- **THEN** the page says so, and the owner can still fill everything in

### Requirement: Fill in what is known
The system SHALL fill in the name, players, playtime, complexity and number of the chosen game. What was filled in before stays, saved or not, and nothing is saved until the owner saves. The owner chooses the main mechanic, with those of BoardGameGeek as help.

#### Scenario: New game
- **WHEN** the owner chooses Azul from the results
- **THEN** the form shows 2 to 4 players, 30 to 45 minutes and complexity 1.77, and the collection is unchanged

#### Scenario: Typed first, looked up later
- **WHEN** the owner typed a description and a playtime for a new game, and then chooses Azul from the results
- **THEN** both are still there, and only what was empty is filled in

#### Scenario: Wrong one first
- **WHEN** the owner chooses Azul Duel by mistake, and then Azul
- **THEN** the form shows the name, players, playtime and complexity of Azul

#### Scenario: Own values stay
- **WHEN** the owner changed the playtime of a game to 60 minutes, and looks it up
- **THEN** the playtime stays 60 minutes, and only what was empty is filled in

### Requirement: Show covers
The system SHALL show the cover from BoardGameGeek on the box of a game with a number, to everyone who may see that game. A game without a cover keeps its coloured box. The name of the game is always there as text.

#### Scenario: Friend looks at the shelf
- **WHEN** a friend opens the shelf, and Azul has a cover
- **THEN** the box of Azul shows its cover, with its name

#### Scenario: Another number
- **WHEN** the owner gives a game another number
- **THEN** the old cover disappears, and that of the new number comes

#### Scenario: Sold game
- **WHEN** a friend asks for the cover of a game that is sold
- **THEN** they do not get it

### Requirement: Keep working without BoardGameGeek
The system SHALL keep everything it got from BoardGameGeek. When BoardGameGeek is away, for however long, the owner and friends see the collection with its covers and details as always. Only looking up a game and getting a new cover have to wait.

#### Scenario: Away for a month
- **WHEN** BoardGameGeek has been away for a month, and a friend opens the shelf and the page of Azul
- **THEN** they see the cover and the details of Azul, and the owner can still add a game by hand

### Requirement: Credit BoardGameGeek
The system SHALL show the "Powered by BGG" logo with a link to BoardGameGeek on every page, for owner, friends and visitors, as soon as it uses data of BoardGameGeek.

#### Scenario: Friend looks at the bottom of a page
- **WHEN** a friend opens the shelf
- **THEN** it shows the logo, which leads to BoardGameGeek

### Requirement: Show covers of expansions
The system SHALL show a small cover from BoardGameGeek with each expansion that has one, on the page of its game.

#### Scenario: Two expansions
- **WHEN** a friend opens Everdell, and only Pearlbrook has a cover
- **THEN** Pearlbrook has a small picture next to its name, and the other expansion only its name
