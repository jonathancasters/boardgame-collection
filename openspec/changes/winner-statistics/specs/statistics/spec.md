## ADDED Requirements

### Requirement: Show personal wins
The system SHALL show people how many plays they won of the ones they joined that have a winner, in which games they won most, and their best scores. A percentage shows from five of those plays on. Plays against the game are counted apart.

#### Scenario: How many times did I win
- **WHEN** Anna joined 8 plays with a winner and won 3
- **THEN** her statistics say that she won 3 of 8, which is 38%

#### Scenario: Too early
- **WHEN** Anna won the only play she joined
- **THEN** her statistics say that she won 1 of 1, without a percentage

### Requirement: Rank the winners
The system SHALL show everyone a ranking of who won most often, with the number of wins and of plays. Who never won is not in it, except for that person. It can show one year or everything.

#### Scenario: Who is on top
- **WHEN** Bram won 5 of 20 and Anna 4 of 6
- **THEN** Bram comes first with 5 wins, and both show how many plays that took

#### Scenario: Nobody is named as a loser
- **WHEN** Cato joined 7 plays and never won
- **THEN** he sees his own 0 of 7, and others do not see him in the ranking
