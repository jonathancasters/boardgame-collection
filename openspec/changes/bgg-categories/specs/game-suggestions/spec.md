## ADDED Requirements

### Requirement: Guess who will like it
The system SHALL expect of each person at the table what score they would give a game. Their own score counts when they gave one. Otherwise it is a guess, shown as a guess, from three things: how high they usually score, their scores for games that look like it, and the scores of others, where someone with the same taste counts more.

#### Scenario: Looks like a favourite
- **WHEN** Anna gave two worker placement games a 9 and two party games a 4, and she knows neither of two other games
- **THEN** the other worker placement game is suggested before the other party game

#### Scenario: Same taste
- **WHEN** Anna agrees with Bram and disagrees with Cato about many games, Bram gave Root a 9 and Cato gave Azul a 9
- **THEN** Anna is expected to like Root more than Azul

### Requirement: See which games are alike
The system SHALL see games as alike when they share categories and mechanisms of BoardGameGeek, tags and complexity. The more they share, the more alike they are, but what many games have counts for little.

#### Scenario: Only what everybody has
- **WHEN** two games only share Hand Management, like half of the shelf
- **THEN** they hardly look alike

#### Scenario: Shares a few things
- **WHEN** two games share half of their categories and mechanisms, and a third one shares one of its four
- **THEN** the first two are more alike

## REMOVED Requirements

### Requirement: Expect who will like it
**Reason**: Games are compared by all their mechanisms.
**Migration**: See "Guess who will like it".
