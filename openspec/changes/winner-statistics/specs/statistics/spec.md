## ADDED Requirements

### Requirement: Show personal wins
The system SHALL show people how many plays they won of the ones they joined that have a winner, and in which game they win most often. Somebody who played alone did not win from anyone. From five of those plays on, it says next to it how many wins luck alone would give at tables of that size. Plays against the game are counted apart.

#### Scenario: How many times did I win
- **WHEN** Anna joined 8 plays with a winner, all with four people, and won 3
- **THEN** her statistics say that she won 3 of 8, and that luck alone gives about 2

#### Scenario: Too early
- **WHEN** Anna won the only play she joined
- **THEN** her statistics say that she won 1 of 1, and nothing about luck

### Requirement: Rank the winners
The system SHALL show everyone a podium of who won most often, and a podium of the best win ratio. The ratio is how many times as often somebody wins as with luck alone, at tables of that size, and counts from ten plays on. Each podium has the first three places and your own row, with the number of wins and of plays. The owner sees everybody. Who never won is only shown to that person and the owner. The podiums start again each year, and all years together stand next to it as soon as there is more than one.

#### Scenario: Most wins
- **WHEN** Bram won 5 of 20 and Anna 4 of 12
- **THEN** Bram comes first among who won most often, with 5 of 20

#### Scenario: Big tables are harder
- **WHEN** Bram won 8 of 16 plays with two people, and Anna 4 of 12 plays with six
- **THEN** Anna has the best ratio with 2 times luck, and Bram has 1 time

#### Scenario: Too few plays
- **WHEN** nobody joined ten plays with a winner yet
- **THEN** the page says from when the ratio counts, without a name

#### Scenario: New year
- **WHEN** Bram won 9 plays in 2027 and Anna the only one in 2028
- **THEN** in 2028 Anna is on top of this year, and Bram of all time

#### Scenario: Nobody is named as a loser
- **WHEN** Daan joined 7 plays and never won, and Cato is fourth
- **THEN** Anna sees neither of them, and Daan sees his own 0 of 7
