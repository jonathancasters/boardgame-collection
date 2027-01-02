## ADDED Requirements

### Requirement: Record who won
The system SHALL ask the owner who won after a play is logged, with everyone who played to choose from. More than one person can win, which is a tie or a team. The owner can say how many others played who are not in the app, and that one of them won. Without a winner there is no result. It can be skipped, filled in later, and corrected. Only the owner can do this. A record of more than one play has no result, because one winner would not say which play was won.

#### Scenario: One tap
- **WHEN** the owner logs Azul with Anna and Bram, and taps the crown of Anna
- **THEN** Anna won that play

#### Scenario: Together in first place
- **WHEN** the owner taps the crowns of Anna and Bram
- **THEN** both won that play

#### Scenario: Somebody else
- **WHEN** a cousin who is not in the app wins
- **THEN** the play has a result, and nobody in the app won it

#### Scenario: Only a loser
- **WHEN** a game has no winner, and the owner fills in nothing
- **THEN** the play has no result, and does not count for any ranking

#### Scenario: Later
- **WHEN** the owner skipped the question, and opens the page of the game the next day
- **THEN** the owner can still say who won

#### Scenario: Once more
- **WHEN** the owner saved who won Skyjo, and plays it again with the same people
- **THEN** one tap opens a new play with the same people, day and expansions

#### Scenario: Twice in one record
- **WHEN** a play has a winner, and the owner changes it to 2 times
- **THEN** the app asks to log the second one apart, and the result stays

#### Scenario: Corrected date
- **WHEN** the owner corrects the day of a play with a result
- **THEN** the result stays

#### Scenario: Was not there
- **WHEN** the owner takes the only winner off the players
- **THEN** the play has no result any more

### Requirement: Record places and scores
The system SHALL let the owner add places and whole-number scores, also below zero, for everyone or for some. When everyone has a score, the app fills in the places that are empty. A crown or a place that the owner gave always goes before the scores. People with the same place share it, and the next place is skipped. The owner says once per game whether the highest or the lowest score wins.

#### Scenario: Scores make the places
- **WHEN** Anna has 72, and Bram and the owner have 65
- **THEN** Anna is first, and the other two share second place

#### Scenario: Lowest wins
- **WHEN** the lowest score wins in Skyjo, and Anna has -3 and Bram 30
- **THEN** Anna is first, and the next play of Skyjo knows this too

#### Scenario: Tie-break
- **WHEN** Anna and Bram both have 65, and the owner gives Anna the crown
- **THEN** Anna is first and Bram second

#### Scenario: Scores without a winner
- **WHEN** only Bram has a score, and nobody has the crown
- **THEN** the app asks who won

### Requirement: Play against the game
The system SHALL let the owner say that everyone won or lost together, with one score for all if they like. Only a score is fine too. A game that is cooperative, or somebody who played alone, gets this question first. After that, a game asks what it asked last time, and the owner can always switch. These plays do not count for who wins most.

#### Scenario: Pandemic
- **WHEN** the owner logs Pandemic, which is cooperative
- **THEN** the app asks if you won or lost together

#### Scenario: Traitor
- **WHEN** a cooperative game had a traitor
- **THEN** the owner can switch, and give the crown to the traitor or to all others

#### Scenario: Alone at the table
- **WHEN** the owner played Wingspan alone and beat it
- **THEN** that is no win over other people

#### Scenario: Three out of five
- **WHEN** people lost Pandemic twice and won it three times
- **THEN** its page says that it was beaten 3 times out of 5

### Requirement: Show the winners of a game
The system SHALL show on the page of a game who won last and when, and who won most often. Everyone who can see the game sees this. Who won most often shows from three results on, when somebody won twice and at most two people share it. Nothing is shown when there is no result.

#### Scenario: Who is the champion
- **WHEN** Anna won Azul twice and Bram once, last, and Cato opens Azul
- **THEN** he sees that Anna won most often, 2 of 3, and that Bram won last

#### Scenario: Too early
- **WHEN** Azul has two results
- **THEN** the page only says who won last

#### Scenario: Removed friend
- **WHEN** a friend who won is removed completely
- **THEN** the play stays with as many people at the table, and somebody who is not in the app won it

### Requirement: Show the best score
The system SHALL show on the page of a game the best score ever with its day and the expansions. It only has a name when that person won that play. Of equal scores, the first one stays.

#### Scenario: High score
- **WHEN** the best score in Everdell was 98, by Lore who won, with Pearlbrook
- **THEN** everyone sees that, with the day and the expansion

### Requirement: Keep private who did not win
The system SHALL show who did not win, and all places and scores of a play, only to the owner and to who played along.

#### Scenario: Who came last
- **WHEN** Cato did not play along, and Bram came last
- **THEN** Cato does not see that Bram played, and Anna who was there sees all places and scores
