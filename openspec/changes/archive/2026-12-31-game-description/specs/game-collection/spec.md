# Spec Delta

## ADDED Requirements

### Requirement: Describe a game
The system SHALL let the owner give a game or an expansion a short description of at most 500 characters, and show it to everyone who can see that game. It is optional, and shown as the owner wrote it in either language.

#### Scenario: What was this about?
- **WHEN** the owner described Everdell as "Build a city of critters", and a friend opens Everdell
- **THEN** the friend reads that description

#### Scenario: Describe an expansion
- **WHEN** the owner described an expansion, and a friend opens its base game
- **THEN** the description stands with that expansion

#### Scenario: Without a description
- **WHEN** a game has no description
- **THEN** its page shows no empty place for it

#### Scenario: Too long
- **WHEN** the owner enters more than 500 characters
- **THEN** the game is not saved, the form explains why, and the text is kept

#### Scenario: Remind the owner
- **WHEN** a game with a description is suggested to the owner
- **THEN** the suggestion shows it
