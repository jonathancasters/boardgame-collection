## ADDED Requirements

### Requirement: Show the best number of players
The system SHALL show on the page of a game with how many players it is best, and with how many it is less fun, according to BoardGameGeek. When the shelf is filtered on a number of players, the games that are best with that number are marked.

#### Scenario: Box says two to four
- **WHEN** Azul is for 2 to 4 players, and people on BoardGameGeek like it best with 2 or 3 and advise against 4
- **THEN** its page says that it is best with 2–3 and less fun with 4

#### Scenario: Three at the table
- **WHEN** a friend filters on 3 players, and Azul is best with 3
- **THEN** the shelf says so with Azul
