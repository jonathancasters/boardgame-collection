## ADDED Requirements

### Requirement: Order expansions
The system SHALL let everybody order the expansions of a game by name, by times played with the most played first, or by the rating of the owner with the highest first. They stand by name until somebody chooses. Expansions that were never played or rated come last, and equal ones stand by name. A game with fewer than two expansions offers no choice.

#### Scenario: Most played expansions
- **WHEN** Carcassonne has Abbey played once, Inns played three times and Traders never, and a friend chooses most played
- **THEN** they see Inns, Abbey, Traders

#### Scenario: Rating of the owner
- **WHEN** the owner gave Traders a 9 and Abbey a 7, and did not rate Inns
- **THEN** in order of the owner's rating they stand as Traders, Abbey, Inns

#### Scenario: Rate in between
- **WHEN** a friend rates an expansion while the most played stand first
- **THEN** the most played still stand first after saving

#### Scenario: One expansion
- **WHEN** a game has one expansion
- **THEN** there is nothing to choose
