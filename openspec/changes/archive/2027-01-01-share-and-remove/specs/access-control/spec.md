## ADDED Requirements

### Requirement: Remove a friend completely
The system SHALL let the owner remove a friend with their access, scores, comments, votes, answers and everything else they said, after a confirmation. Plays stay without that friend. It MUST NOT remove somebody who still has a game of the owner.

#### Scenario: Gone completely
- **WHEN** the owner removes Anna completely
- **THEN** she is signed out and in no list any more, and the plays and ratings of others stay

#### Scenario: Played without the owner
- **WHEN** Anna and Bram played Root without the owner, and the owner removes both
- **THEN** that play still counts for Root, and not as a play of the owner

#### Scenario: Still has a game
- **WHEN** the owner removes Anna while she has Azul at home
- **THEN** she is not removed, and the page says that she still has a game
