## MODIFIED Requirements

### Requirement: Move an arrived game to the shelf
The system SHALL let the owner add a wish to the collection with what is already known filled in. The wish leaves the list once the game is saved.

#### Scenario: It is here
- **WHEN** the owner says that a wanted game has arrived, and saves
- **THEN** the game stands on the shelf and is gone from the want list

#### Scenario: Expansion arrives
- **WHEN** a wanted expansion of a game on the shelf arrives
- **THEN** it is added to that game

#### Scenario: Changed their mind
- **WHEN** the owner opens that form and leaves without saving
- **THEN** the wish is still on the list
