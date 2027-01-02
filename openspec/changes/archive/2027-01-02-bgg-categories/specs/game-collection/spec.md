## ADDED Requirements

### Requirement: Search and filter the shelf
The system SHALL let the owner and friends search by name and filter by category, mechanism, complexity level, player count, playing time and tags. A game fits the time when even its longest playtime does. The list shows base games. The categories and mechanisms to choose from are those of the games on the shelf.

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

#### Scenario: Only an hour left
- **WHEN** a friend filters on at most 60 minutes, Everdell takes 40 to 60 minutes and Root 60 to 90
- **THEN** Everdell is listed, and Root and games without a playtime are not

#### Scenario: Filter on a mechanism
- **WHEN** a friend filters on the mechanism Cooperative Game
- **THEN** only games are listed that BoardGameGeek files under it

#### Scenario: What does it mean
- **WHEN** a friend filters on Open Drafting, and does not know that word
- **THEN** a link leads to the explanation on BoardGameGeek

### Requirement: Add a game with a name
The system SHALL let the owner add a game with only a name. Player count, playtime, complexity, BGG number and tags are optional.

#### Scenario: Add with the minimum
- **WHEN** the owner saves a game with a name
- **THEN** the game appears in the collection as owned

#### Scenario: Missing name
- **WHEN** the owner saves a game without a name
- **THEN** the game is not saved and the form asks for one

### Requirement: Show what kind of game it is
The system SHALL show on the page of a game the categories and mechanisms of BoardGameGeek, in its own words. The mechanisms only show after a tap, because there can be many. Each of them leads to the games on the shelf that have it. A page with all categories and mechanisms on the shelf shows with how many games each one is, with those of only one game behind a tap when there are many.

#### Scenario: Abstract strategy
- **WHEN** a friend opens Azul
- **THEN** they see its categories, and how many mechanisms it has

#### Scenario: All kinds
- **WHEN** a friend opens the page with kinds of games
- **THEN** the most used categories and mechanisms come first, and what is not on the shelf is not there

#### Scenario: Not asked yet
- **WHEN** BoardGameGeek was not asked about a game yet, or it has no number
- **THEN** its page shows no categories or mechanisms

### Requirement: Manage labels
The system SHALL let the owner add, rename and explain "good for" labels, in English, Dutch or both, and MUST refuse to delete one that is in use. When one language is missing, the other is shown. Everyone can read what the labels mean.

#### Scenario: Delete a label in use
- **WHEN** the owner deletes a label that a game uses
- **THEN** it is kept and the owner sees how many games use it

#### Scenario: Only one name filled in
- **WHEN** a label has only a Dutch name and someone uses the app in English
- **THEN** the Dutch name is shown

#### Scenario: Own words
- **WHEN** the owner changes the explanation of a label
- **THEN** friends read his words

#### Scenario: Good for what
- **WHEN** a friend wonders what "just the two of us" means
- **THEN** a page says that such a game is really good with two, and shows those games

## MODIFIED Requirements

### Requirement: Start with a short list of labels
The system SHALL offer a short list of "good for" labels from the start, with a name and an explanation in both languages. A better list in a new version MUST NOT change what the owner renamed or explained himself, and MUST NOT take a label away from a game.

#### Scenario: First time
- **WHEN** the owner opens the labels of a new collection
- **THEN** there are 7 "good for" labels, each explained in English and Dutch

#### Scenario: Own labels
- **WHEN** a new version has better labels, and the owner renamed "Party" and uses "Experts" for a game
- **THEN** his name for it stays, and so does "Experts"

## REMOVED Requirements

### Requirement: Search and filter the collection
**Reason**: The filters are those of BoardGameGeek.
**Migration**: See "Search and filter the shelf".

### Requirement: Add a game by hand
**Reason**: Nobody chooses a main mechanic any more.
**Migration**: See "Add a game with a name".

### Requirement: Manage mechanics and tags
**Reason**: The mechanisms come from BoardGameGeek.
**Migration**: See "Manage labels".

### Requirement: Name mechanics and tags in both languages
**Reason**: The mechanisms come from BoardGameGeek.
**Migration**: See "Manage labels".

### Requirement: Explain mechanics
**Reason**: BoardGameGeek explains them.
**Migration**: See "Show what kind of game it is" and "Manage labels".

### Requirement: Add extra mechanics
**Reason**: BoardGameGeek names all mechanisms of a game.
**Migration**: What the owner chose is removed.

### Requirement: Compare games by what they are
**Reason**: There is no mechanic "Other" any more.
**Migration**: None.
