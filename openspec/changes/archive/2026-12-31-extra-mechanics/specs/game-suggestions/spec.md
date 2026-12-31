# Spec Delta

## MODIFIED Requirements

### Requirement: Expect who will like it
The system SHALL expect of each person at the table what score they would give a game. Their own score counts when they gave one. Otherwise it is a guess, shown as a guess, from three things: how high they usually score, their scores for games that look like it, and the scores of others, where someone with the same taste counts more. Games look alike when they share the main mechanic, tags and complexity. Sharing another mechanic counts too, but less.

#### Scenario: Looks like a favourite
- **WHEN** Anna gave two worker placement games a 9 and two party games a 4, and she knows neither of two other games
- **THEN** the other worker placement game is suggested before the other party game

#### Scenario: Same taste
- **WHEN** Anna agrees with Bram and disagrees with Cato about many games, Bram gave Root a 9 and Cato gave Azul a 9
- **THEN** Anna is expected to like Root more than Azul

#### Scenario: Shares an extra mechanic
- **WHEN** a game has drafting as its main mechanic, a second one has it as an extra mechanic, and a third one does not have it
- **THEN** the first looks more like the second than like the third

#### Scenario: Only an extra in common
- **WHEN** Anna loves Everdell, a worker placement game with some drafting, and Blood Rage is an area control game with some drafting
- **THEN** Blood Rage is not said to look like Everdell
