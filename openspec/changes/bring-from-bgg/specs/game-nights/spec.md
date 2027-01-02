## ADDED Requirements

### Requirement: Pick the game that you bring
The system SHALL suggest games from BoardGameGeek while a guest types the name of a game to bring. What the guest picks is linked, and shows its players, playtime and complexity on the list. Who picks nothing brings the game with the name as typed. Without an answer from BoardGameGeek, bringing a game works all the same.

#### Scenario: Which Heat
- **WHEN** Bram types "heat" and picks Heat: Pedal to the Metal
- **THEN** that game is on the list with its playtime, and the evening is longer

#### Scenario: Not on BoardGameGeek
- **WHEN** Bram types "Grandma's goose game" and picks nothing
- **THEN** it is on the list with that name

#### Scenario: BoardGameGeek is away
- **WHEN** BoardGameGeek does not answer, and Bram brings "Heat"
- **THEN** it is on the list with that name

### Requirement: Show covers on the list
The system SHALL show a small cover with each game on the list of a game night that has one, also with a linked game that a guest brings. Only who is invited can see the cover of a game that a guest brings.

#### Scenario: Recognise the box
- **WHEN** Azul is on the list and Bram brings a linked Heat
- **THEN** Anna sees both covers, and somebody who is not invited cannot open that of Heat
