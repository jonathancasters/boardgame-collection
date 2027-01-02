## MODIFIED Requirements

### Requirement: Show personal favourites
The system SHALL show the owner and friends the games they gave their highest score, and the category, mechanism and complexity level that stand out, with their average score and number of games. A complexity level needs at least two games, and a category or mechanism four and half a point more than usual. Many good scores count for more than a few. When nothing scores clearly better than all their games, nothing stands out.

#### Scenario: Favourite game
- **WHEN** a friend rated Azul 9 and Root 7
- **THEN** Azul is shown as their favourite so far

#### Scenario: Favourite mechanic
- **WHEN** a friend rated four games with dice 9, 9, 8 and 9, and two with cards 9 and 3
- **THEN** dice is their favourite mechanism, with 8.8 on average for 4 games

#### Scenario: Nothing stands out
- **WHEN** a friend gave all games a 7
- **THEN** no favourite mechanism is shown

#### Scenario: Nothing rated yet
- **WHEN** a friend who rated nothing opens the statistics
- **THEN** the page invites them to rate a first game

### Requirement: Show what the collection offers
The system SHALL show the owner how many games suit each number of players at each complexity level, and how many games are missing there because one of those is unknown. From five plays on with known players, it also shows with how many people they usually are, and how many games suit that. From ten plays on, it shows for the most owned categories how many of those games had a turn.

#### Scenario: Gap
- **WHEN** no challenging game supports 6 players
- **THEN** the page shows 0 for challenging games with 6 players

#### Scenario: Unknown complexity
- **WHEN** nobody filled in the complexity of Root
- **THEN** the page says that one game is missing

#### Scenario: Usually with four
- **WHEN** four of five plays were with 4 people
- **THEN** the page says that they are usually with 4, and how many games suit that

#### Scenario: Bought but not played
- **WHEN** the owner has 8 games with dice as their category, and 3 of them were played
- **THEN** the page shows 3 of 8

### Requirement: Point to games of the favourite kind
The system SHALL show the owner and friends games on the shelf with their favourite mechanism that they did not rate or play yet.

#### Scenario: More of the same
- **WHEN** dice is the favourite mechanism of Anna, and she never played or rated King of Tokyo, a game with dice
- **THEN** it is shown as not tried yet
