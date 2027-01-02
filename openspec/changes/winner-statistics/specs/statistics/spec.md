## ADDED Requirements

### Requirement: Show personal wins
The system SHALL show people how many plays they won of the ones they joined that have a winner, and in which game they win most often. Somebody who played alone did not win from anyone. From five of those plays on, somebody who does better than luck sees how many wins luck alone would give at tables of that size. Plays against the game are counted apart.

#### Scenario: How many times did I win
- **WHEN** Anna joined 8 plays with a winner, all with four people, and won 3
- **THEN** her statistics say that she won 3 of 8, and that luck alone gives about 2

#### Scenario: Too early
- **WHEN** Anna won the only play she joined
- **THEN** her statistics say that she won 1 of 1, and nothing about luck

### Requirement: Rank the winners
The system SHALL show everyone a podium of who won most often, with the number of wins and of plays. It starts again each year, and all years together stand next to it as soon as there is more than one. A podium has the first three places and your own row. Who never won is only shown to that person, and the owner sees everybody.

#### Scenario: Most wins
- **WHEN** Bram won 5 of 20 and Anna 4 of 12
- **THEN** Bram comes first among who won most often, with 5 of 20

#### Scenario: New year
- **WHEN** Bram won 9 plays in 2027 and Anna the only one in 2028
- **THEN** in 2028 Anna is on top of this year, and Bram of all time

#### Scenario: Nobody is named as a loser
- **WHEN** Daan joined 7 plays and never won, and Cato is fourth
- **THEN** Anna sees neither of them, and Daan sees his own 0 of 7

### Requirement: Rank the best ratio
The system SHALL show next to it a podium of the best win ratio: how many times as often somebody wins as with luck alone, at tables of that size. It counts from ten plays on, and equal numbers share a place. Only the owner sees who wins less often than by luck.

#### Scenario: Big tables are harder
- **WHEN** Bram won 8 of 16 plays with two people, and Anna 4 of 12 plays with six
- **THEN** Anna has the best ratio with 2 times luck, and Bram has 1 time

#### Scenario: Too few plays
- **WHEN** nobody joined ten plays with a winner yet
- **THEN** the page says from when the ratio counts, without a name

## MODIFIED Requirements

### Requirement: Show friends only their own part
The system SHALL show friends the statistics about themselves, the taste map and who wins most, and the owner the same about himself. What the collection, all plays and all people together say stands on a page of its own, that MUST be shown to the owner only, including how often other people played and how complex games felt. Of who wins most, friends see the number of plays too.

#### Scenario: Friend opens the statistics
- **WHEN** a friend opens the statistics
- **THEN** they see their own favourites, the taste map and who wins most, and nothing else about the plays of other people

#### Scenario: Page about the collection
- **WHEN** a friend opens the address of the statistics about the collection
- **THEN** access is refused

### Requirement: Count base games in the collection
The system SHALL base the statistics on base games that are in the collection. Plays and ratings of sold games MUST NOT count, except in the number of plays per month and in who won. Who won also counts for games of other people.

#### Scenario: Sold game
- **WHEN** a game with the most plays is sold
- **THEN** it leaves the most played games, and its plays still count in their month
