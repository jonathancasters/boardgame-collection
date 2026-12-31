# Spec Delta

## ADDED Requirements

### Requirement: Give a playtime as a range
The system SHALL let the owner give a game a shortest and a longest playtime in minutes, and show both to everyone. When the owner gives only one of them, the game always takes that long.

#### Scenario: From and up to
- **WHEN** the owner gives Everdell a playtime of 40 to 80 minutes
- **THEN** its page shows 40 to 80 minutes

#### Scenario: One number
- **WHEN** the owner fills in only 45 minutes, as shortest or as longest playtime
- **THEN** the page shows 45 minutes

#### Scenario: Playtime the wrong way round
- **WHEN** the owner enters 80 to 40 minutes
- **THEN** the game is not saved, the form explains why, and what was typed is kept

#### Scenario: Known before
- **WHEN** a game got a playtime of 45 minutes before ranges existed
- **THEN** it still takes 45 minutes
