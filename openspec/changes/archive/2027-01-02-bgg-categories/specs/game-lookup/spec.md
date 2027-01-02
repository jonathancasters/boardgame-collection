## MODIFIED Requirements

### Requirement: Fill in what is known
The system SHALL fill in the name, players, playtime, complexity and number of the chosen game. What was filled in before stays, saved or not, and nothing is saved until the owner saves.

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
