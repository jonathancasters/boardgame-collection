## MODIFIED Requirements

### Requirement: Search and filter the collection
The system SHALL let the owner and friends search by name and filter by mechanic, complexity level, player count, playing time and tags. A game fits the time when even its longest playtime does. The list shows base games. A game is found by its main mechanic and by its extra ones.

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

#### Scenario: Only an hour left
- **WHEN** a friend filters on at most 60 minutes, Everdell takes 40 to 60 minutes and Root 60 to 90
- **THEN** Everdell is listed, and Root and games without a playtime are not
