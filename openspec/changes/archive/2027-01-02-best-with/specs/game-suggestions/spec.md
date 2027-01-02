## ADDED Requirements

### Requirement: Prefer a good number of players
The system SHALL suggest a game sooner when it is best with this number of players according to BoardGameGeek, and later when most people there would not play it with this number. It says so with the suggestion. When an expansion is needed for this number, this does not count.

#### Scenario: Best with two
- **WHEN** two people like Azul and Coup equally, and Azul is best with two
- **THEN** Azul is suggested first

#### Scenario: Just the two of us
- **WHEN** the owner asks for a game for two, and Azul is best with two
- **THEN** the suggestion says so, and names BoardGameGeek

#### Scenario: Needs an expansion
- **WHEN** Everdell only suits this number with an expansion
- **THEN** nothing is said about the number of players
