## ADDED Requirements

### Requirement: Record who won
The system SHALL ask the owner who won after a play is logged, with everyone who played to choose from. More than one person can win, which is a tie or a team. "Somebody who is not in the app" can win too. It can be skipped, filled in later, and corrected. Only the owner can do this. A record of more than one play has no result, because one winner would not say which play was won.

#### Scenario: One tap
- **WHEN** the owner logs Azul with Anna and Bram, and taps Anna
- **THEN** Anna won that play

#### Scenario: Together in first place
- **WHEN** the owner taps Anna and Bram
- **THEN** both won that play

#### Scenario: Somebody else
- **WHEN** a cousin who is not in the app wins
- **THEN** the play has a result, and nobody in the app won it

#### Scenario: Later
- **WHEN** the owner skipped the question, and opens that play the next day
- **THEN** the owner can still say who won

#### Scenario: Twice on one evening
- **WHEN** the owner logs a play as 2 times
- **THEN** the app does not ask who won, and says that two separate plays can each have a winner

#### Scenario: Somebody leaves the list of players
- **WHEN** the owner corrects a play, and Anna was not there after all
- **THEN** her place and score of that play are gone

### Requirement: Record places and scores
The system SHALL let the owner add places and whole-number scores, for everyone or for some. When everyone has a score, the app fills in the places, and the owner can still change them. People with the same place share it. The owner says once per game whether the highest or the lowest score wins.

#### Scenario: Scores make the places
- **WHEN** Anna has 72, Bram 65 and the owner 65
- **THEN** Anna is first, and the other two share second place

#### Scenario: Lowest wins
- **WHEN** the lowest score wins in Skyjo, and Anna has 12 and Bram 30
- **THEN** Anna is first, and the next play of Skyjo knows this too

#### Scenario: Tie-break
- **WHEN** Anna and Bram both have 65, and Anna wins on tiles left over
- **THEN** the owner can put Anna first and Bram second

### Requirement: Play against the game
The system SHALL let the owner say that everyone won or lost together, with one score for all if they like. For a cooperative game, the app asks this first. These plays do not count for who wins most.

#### Scenario: Pandemic
- **WHEN** the owner logs Pandemic, which is cooperative
- **THEN** the app asks if you won or lost together

#### Scenario: Three out of five
- **WHEN** people lost Pandemic twice and won it three times
- **THEN** its page says that it was beaten 3 times out of 5

### Requirement: Show the winners of a game
The system SHALL show on the page of a game who won last and when, who won most often, and the best score ever with who reached it. Everyone who can see the game sees this. The names of who did not win, with their places and scores, are only for the owner and for who played along. Nothing is shown when there is no result.

#### Scenario: Who is the champion
- **WHEN** Anna won Azul twice and Bram once, and Cato opens Azul
- **THEN** he sees that Anna won most often, and who won last

#### Scenario: Shared
- **WHEN** Anna and Bram both won Azul twice
- **THEN** both are named as who won most often

#### Scenario: High score
- **WHEN** the best score in Azul was 98, by Lore
- **THEN** everyone sees that, and when it was

#### Scenario: Who came last
- **WHEN** Cato did not play along, and Bram came last
- **THEN** Cato does not see that Bram played

#### Scenario: Removed friend
- **WHEN** a friend who won is removed completely
- **THEN** the play stays, and nobody in the app won it
