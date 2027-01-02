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
The system SHALL show everyone two rankings: who won most often, and who has the best win ratio. Both show the number of wins and of plays. The ratio only counts from five plays on. The rankings start again each year, and all years together stand next to it. Who never won is not in them, except for that person.

#### Scenario: Most wins
- **WHEN** Bram won 5 of 20 and Anna 4 of 6
- **THEN** Bram comes first among who won most, with 5 of 20

#### Scenario: Best ratio
- **WHEN** Bram won 5 of 20 and Anna 4 of 6
- **THEN** Anna comes first among the best ratios, with 67%

#### Scenario: Won the only one
- **WHEN** Cato won 1 of 1
- **THEN** he is not among the best ratios yet

#### Scenario: New year
- **WHEN** Bram won 9 plays in 2027 and Anna the only one in 2028
- **THEN** in 2028 Anna is on top of this year, and Bram of all time

#### Scenario: Nobody is named as a loser
- **WHEN** Daan joined 7 plays and never won
- **THEN** he sees his own 0 of 7, and others do not see him in the rankings
