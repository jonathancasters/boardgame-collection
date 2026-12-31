# Spec Delta

## MODIFIED Requirements

### Requirement: Suggest only what can be played
The system SHALL suggest only base games on the shelf that suit the number of players, and the time and highest complexity if the owner gives those. A game fits the time when even its longest playtime does. An expansion on the shelf can make a game suit more or fewer players, and is then named. A game that lacks one of the facts that were asked for is not suggested, but listed so that the owner can complete it. Sold games and games of others are never suggested.

#### Scenario: Five players
- **WHEN** five people play, Azul is for 2 to 4 players and Codenames for 2 to 8
- **THEN** Codenames can be suggested and Azul cannot

#### Scenario: Room for one more
- **WHEN** five people play, Everdell is for 1 to 4 players and its expansion on the shelf for 1 to 6
- **THEN** Everdell can be suggested, together with that expansion

#### Scenario: Short evening
- **WHEN** the owner asks for at most 60 minutes and nothing harder than normal
- **THEN** no longer or more complex game is suggested

#### Scenario: Might take too long
- **WHEN** the owner asks for at most 60 minutes, and a game takes 45 to 90
- **THEN** it is not suggested

#### Scenario: Unknown number of players
- **WHEN** nobody filled in for how many players Root is
- **THEN** Root is not suggested, and the page says that this is missing
