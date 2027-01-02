# statistics Specification

## Purpose

Shows people what their ratings and plays say about them, and the owner what they say about the collection.

## Requirements

### Requirement: Show friends only their own part
The system SHALL show friends the statistics about themselves, the taste map and who wins most, and the owner the same about himself. What the collection, all plays and all people together say stands on a page of its own, that MUST be shown to the owner only, including how often other people played and how complex games felt. Of who wins most, friends see the number of plays too.

#### Scenario: Friend opens the statistics
- **WHEN** a friend opens the statistics
- **THEN** they see their own favourites, the taste map and who wins most, and nothing else about the plays of other people

#### Scenario: Page about the collection
- **WHEN** a friend opens the address of the statistics about the collection
- **THEN** access is refused

### Requirement: Show personal favourites
The system SHALL show the owner and friends the games they gave their highest score, and the category, mechanism and complexity level that stand out, with their average score and number of games. A complexity level needs at least two games, and a category or mechanism four and half a point more than usual. Many good scores count for more than a few. When nothing scores clearly better than all their games, nothing stands out.

#### Scenario: Favourite game
- **WHEN** a friend rated Azul 9 and Root 7
- **THEN** Azul is shown as their favourite so far

#### Scenario: Favourite mechanic
- **WHEN** a friend rated four games with dice 9, 9, 8 and 9, and two with cards 9 and 3
- **THEN** dice is their favourite mechanism, with 8.8 on average for 4 games

#### Scenario: Nothing stands out
- **WHEN** a friend gave all games a 7
- **THEN** no favourite mechanism is shown

#### Scenario: Nothing rated yet
- **WHEN** a friend who rated nothing opens the statistics
- **THEN** the page invites them to rate a first game

### Requirement: Show how often someone joined
The system SHALL count for the owner and friends only the plays that they joined themselves, for each year, with the games they played most that year. A play without players counts for the owner.

#### Scenario: Own plays
- **WHEN** a friend was a player in 2 of the 5 plays of a game this year
- **THEN** their statistics show 2 for that game

### Requirement: Suggest games from people with the same taste
The system SHALL suggest the owner and friends games that they have not rated, and that someone rated 8 or higher whose scores differ from theirs by 1.25 points or less on average.

#### Scenario: Something for you
- **WHEN** Anna and Bram have the same taste, and Bram rated a game 9 that Anna has not rated
- **THEN** Anna sees that game as a suggestion, with Bram's name and score

### Requirement: Count base games in the collection
The system SHALL base the statistics on base games that are in the collection. Plays and ratings of sold games MUST NOT count, except in the number of plays per month and in who won. Who won also counts for games of other people.

#### Scenario: Sold game
- **WHEN** a game with the most plays is sold
- **THEN** it leaves the most played games, and its plays still count in their month

### Requirement: Show when games are played
The system SHALL show the owner the plays in each month of a calendar year, with the games and people that were at the table most often that year. It starts with the newest year with plays, and offers the others. Months that are still to come look different from months without plays, and a single play MUST NOT look like a busy month.

#### Scenario: Plays per month
- **WHEN** 3 plays were logged in January and 1 in February
- **THEN** the page shows 3 for January and 1 for February

#### Scenario: Another year
- **WHEN** the owner chooses 2026
- **THEN** the page shows the plays of 2026

### Requirement: Show which games wait for a turn
The system SHALL show the owner the games that should come on the table: first what most friends asked for, with their names, then what was never played, and then what was not played for the longest time. Among equals, the owner's favourites come first. Games that are lent out, or that were played in the last 30 days without anybody asking, are left out.

#### Scenario: Somebody asked
- **WHEN** Anna and Bram would like to play Uno, and Root was never played
- **THEN** Uno comes before Root, and the page says that Anna and Bram asked for it

#### Scenario: Never played
- **WHEN** two games were never played and the owner rated one of them 9
- **THEN** that game is first on the list

### Requirement: Compare taste
The system SHALL compare two people by the average difference between their scores for the base games that both rated: nearly the same taste up to 1.25 points, a bit alike up to 2, and a different taste above that. A comparison on fewer than four games is a guess: it MUST be shown as one, with how many games are still needed, and MUST NOT be used for suggestions or groups.

#### Scenario: Same taste
- **WHEN** Anna and Bram rated the same four games and differ by 1 point on one of them
- **THEN** their difference is 0.25 points, which is nearly the same taste

#### Scenario: Too little in common
- **WHEN** two people have one rated game in common
- **THEN** their comparison is shown as a guess that needs 3 more games

### Requirement: Draw a taste map
The system SHALL place everyone who rated a game that someone else rated too on a map, where a small difference in taste means a short distance. It connects people whose scores differ by 1.25 points or less on average, and shows whether that is certain or a guess. Friends never see the names of people who rated nothing.

#### Scenario: First ratings
- **WHEN** four people rated only one game, the same one
- **THEN** all four are on the map, and the map says that their places are still a guess

#### Scenario: Two circles of friends
- **WHEN** Bram and Cato rated the same game, and Daan and Emma rated another one
- **THEN** all four are on the map, and the map says that the distance between the two pairs means nothing yet

#### Scenario: Someone who never rated
- **WHEN** the owner added someone only as a player, and a friend opens the statistics
- **THEN** the friend does not see that name

#### Scenario: Nobody to compare
- **WHEN** no two people rated the same game
- **THEN** the page explains what is needed instead of showing a map

### Requirement: Show groups with the same taste
The system SHALL surround people on the map who form a group: on average, their scores differ by 1.25 points or less, and none of those comparisons is a guess. A group is named after the game that its members rate highest together, when that is 6 or higher on average.

#### Scenario: Two groups
- **WHEN** Anna and Bram agree, Cato and Daan agree, and the two pairs do not
- **THEN** each pair stands close together in its own group, far from the other pair

#### Scenario: Name of a group
- **WHEN** Anna and Bram form a group, and both rate Azul highest
- **THEN** their group is called Team Azul

### Requirement: Look closer at one person
The system SHALL show the comparisons of one person, most alike first, with the games that both love: those that both rated 8 or higher. The owner can choose anyone on the map. Friends see only their own comparisons.

#### Scenario: Owner chooses someone
- **WHEN** the owner chooses Anna on the map
- **THEN** they see how far everyone is from Anna, starting with the person who is most like her

#### Scenario: Friend looks at the map
- **WHEN** a friend opens the statistics
- **THEN** they see how far others are from themselves, and cannot see how two others compare

### Requirement: Show where opinions differ
The system SHALL show the owner and friends the games on which they differ most from the others, from one point on, next to what the others gave. The others have no names there, and at least two of them rated the game. It SHALL show the owner who is stricter and who is milder than the others for the same games, for everyone who shares at least five rated games with somebody.

#### Scenario: Biggest difference
- **WHEN** Anna rates a game 3 and two others give it 9 and 8
- **THEN** it is listed before a game where they differ by 2 points, with a 9 and an 8 next to her 3

#### Scenario: Strict for the same games
- **WHEN** Anna gives five games a 6, and Bram and Cato give them an 8
- **THEN** Anna is the strictest, by 2 points

### Requirement: Compare complexity with how complex games felt
The system SHALL show the owner for which games the average answer clearly differs from the known complexity, by at least 0.75, with the biggest difference first. This needs two answers, because one person chooses a whole level. Easy counts as 1.5, normal as 2.5, challenging as 3.5 and hard as 4.5.

#### Scenario: More complex than it looks
- **WHEN** a game has complexity 2.0 and two people say it felt challenging
- **THEN** the page shows 3.5 next to 2.0

#### Scenario: One answer
- **WHEN** only one person said how complex a game felt
- **THEN** it is not shown yet

### Requirement: Show what the collection offers
The system SHALL show the owner how many games suit each number of players at each complexity level, and how many games are missing there because one of those is unknown. From five plays on with known players, it also shows with how many people they usually are, and how many games suit that. From ten plays on, it shows for the most owned categories how many of those games had a turn.

#### Scenario: Gap
- **WHEN** no challenging game supports 6 players
- **THEN** the page shows 0 for challenging games with 6 players

#### Scenario: Unknown complexity
- **WHEN** nobody filled in the complexity of Root
- **THEN** the page says that one game is missing

#### Scenario: Usually with four
- **WHEN** four of five plays were with 4 people
- **THEN** the page says that they are usually with 4, and how many games suit that

#### Scenario: Bought but not played
- **WHEN** the owner has 8 games with dice as their category, and 3 of them were played
- **THEN** the page shows 3 of 8

### Requirement: Look back at the year
The system SHALL show the owner and friends how often they played in a year, how many different games and for how long as far as plays were timed, what was on the table most often, how many games were new to them, and from five plays on how the plays were spread over the year. It starts with the newest year in which they played, and offers the others. In the first year that plays were logged, nothing is called new, because every game would be.

#### Scenario: This year
- **WHEN** Anna joined two plays of Azul this year, of which one was timed at 45 minutes, and one of Root
- **THEN** she reads 3 times, 2 games and 45 minutes, with Azul most often

#### Scenario: New to her
- **WHEN** Anna played Azul last year, and Azul and Root this year
- **THEN** one game was new to her

#### Scenario: January
- **WHEN** Anna did not play yet this year
- **THEN** she still sees last year

#### Scenario: Another year of her own
- **WHEN** Anna chooses 2028 in 2029
- **THEN** she sees what she played in 2028

### Requirement: Point out hidden gems
The system SHALL show the owner and friends the games that they gave 8 or more, and that at most one other person rated. This starts when four people have rated something.

#### Scenario: Nobody else knows it
- **WHEN** Anna gave Coup a 9, and nobody else rated it
- **THEN** Coup is one of her hidden gems

### Requirement: Compare with BoardGameGeek
The system SHALL show the owner and friends how many points more or less they give on average than people on BoardGameGeek. This needs three of their games with a score there.

#### Scenario: Milder
- **WHEN** Anna gave three games 9, and people on BoardGameGeek gave them 7, 8 and 7.5
- **THEN** she reads that she gives 1.5 points more on average

### Requirement: Point to games of the favourite kind
The system SHALL show the owner and friends games on the shelf with their favourite mechanism that they did not rate or play yet.

#### Scenario: More of the same
- **WHEN** dice is the favourite mechanism of Anna, and she never played or rated King of Tokyo, a game with dice
- **THEN** it is shown as not tried yet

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
