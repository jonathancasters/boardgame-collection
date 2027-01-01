# statistics Specification

## Purpose

Shows people what their ratings and plays say about them, and the owner what they say about the collection.

## Requirements

### Requirement: Show friends only their own part
The system SHALL show friends the statistics about themselves and the taste map. Everything else MUST be shown to the owner only, including how often other people played and how complex games felt.

#### Scenario: Friend opens the statistics
- **WHEN** a friend opens the statistics
- **THEN** they see their own favourites and the taste map, and nothing about the plays of other people

### Requirement: Show personal favourites
The system SHALL show the owner and friends the games they gave their highest score, and the main mechanic and complexity level that they score highest on average. A mechanic or level needs at least two games that they rated.

#### Scenario: Favourite game
- **WHEN** a friend rated Azul 9 and Root 7
- **THEN** Azul is shown as their favourite so far

#### Scenario: Favourite mechanic
- **WHEN** a friend rated two games with dice 8 and 9, and one cooperative game 10
- **THEN** dice is their favourite mechanic, with 8.5 on average

#### Scenario: Nothing rated yet
- **WHEN** a friend who rated nothing opens the statistics
- **THEN** the page invites them to rate a first game

### Requirement: Show how often someone joined
The system SHALL show the owner and friends how often they played themselves, and which games they played most.

#### Scenario: Own plays
- **WHEN** a friend was a player in 2 of the 5 plays of a game
- **THEN** their statistics show 2 for that game

### Requirement: Suggest games from people with the same taste
The system SHALL suggest the owner and friends games that they have not rated, and that someone rated 8 or higher whose scores differ from theirs by 1.5 points or less on average.

#### Scenario: Something for you
- **WHEN** Anna and Bram have the same taste, and Bram rated a game 9 that Anna has not rated
- **THEN** Anna sees that game as a suggestion, with Bram's name and score

### Requirement: Count base games in the collection
The system SHALL base the statistics on base games that are in the collection. Plays and ratings of sold games MUST NOT count, except in the number of plays per month.

#### Scenario: Sold game
- **WHEN** a game with the most plays is sold
- **THEN** it leaves the most played games, and its plays still count in their month

### Requirement: Show when games are played
The system SHALL show the owner the number of plays in each of the last 12 months, the most played games, and how often each person played.

#### Scenario: Plays per month
- **WHEN** 3 plays were logged in January and 1 in February
- **THEN** the page shows 3 for January and 1 for February

### Requirement: Show which games wait for a turn
The system SHALL show the owner the games that were not played for the longest time, with games that were never played first. Among equals, the owner's favourites come first.

#### Scenario: Never played
- **WHEN** two games were never played and the owner rated one of them 9
- **THEN** that game is first on the list

### Requirement: Compare taste
The system SHALL compare two people by the average difference between their scores for the base games that both rated. A comparison on fewer than three games is a guess: it MUST be shown as one, with how many games are still needed, and MUST NOT be used for suggestions or groups.

#### Scenario: Same taste
- **WHEN** Anna and Bram rated the same three games and differ by 1 point on one of them
- **THEN** their difference is 0.3 points

#### Scenario: Too little in common
- **WHEN** two people have one rated game in common
- **THEN** their comparison is shown as a guess that needs 2 more games

### Requirement: Draw a taste map
The system SHALL place everyone who rated a game that someone else rated too on a map, where a small difference in taste means a short distance. It connects people whose scores differ by 1.5 points or less on average, and shows whether that is certain or a guess. Friends never see the names of people who rated nothing.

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
The system SHALL surround people on the map who form a group: on average, their scores differ by 1.5 points or less, and none of those comparisons is a guess. A group is named after the game that its members rate highest together, when that is 6 or higher on average.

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
The system SHALL show the owner the games on which the owner's rating and the friends' average differ most, and the average score of each person who rated at least three games, with the strictest first.

#### Scenario: Biggest difference
- **WHEN** the owner rates a game 9 and friends rate it 4 on average
- **THEN** it is listed before a game where they differ by 2 points

### Requirement: Compare complexity with how complex games felt
The system SHALL show the owner, for each game with a known complexity and at least one answer, the average answer next to that complexity, with the biggest difference first. Easy counts as 1.5, normal as 2.5, challenging as 3.5 and hard as 4.5.

#### Scenario: More complex than it looks
- **WHEN** a game has complexity 2.0 and two people say it felt challenging
- **THEN** the page shows 3.5 next to 2.0

### Requirement: Show what the collection offers
The system SHALL show the owner how many games suit each number of players at each complexity level, and how many games there are per main mechanic.

#### Scenario: Gap
- **WHEN** no challenging game supports 6 players
- **THEN** the page shows 0 for challenging games with 6 players

### Requirement: Look back at the year
The system SHALL show the owner and friends how often they played this year, how many different games and for how long as far as plays were timed, what was on the table most often, and how many games were new to them. In a new year without plays, this is still about the year before. In the first year that plays were logged, nothing is called new, because every game would be.

#### Scenario: This year
- **WHEN** Anna joined two plays of Azul this year, of which one was timed at 45 minutes, and one of Root
- **THEN** she reads 3 times, 2 games and 45 minutes, with Azul most often

#### Scenario: New to her
- **WHEN** Anna played Azul last year, and Azul and Root this year
- **THEN** one game was new to her

#### Scenario: January
- **WHEN** Anna did not play yet this year
- **THEN** she still sees last year

### Requirement: Point out hidden gems
The system SHALL show the owner and friends the games that they gave 8 or more, and that at most one other person rated. This starts when four people have rated something.

#### Scenario: Nobody else knows it
- **WHEN** Anna gave Coup a 9, and nobody else rated it
- **THEN** Coup is one of her hidden gems

### Requirement: Compare with BoardGameGeek
The system SHALL show the owner and friends how many points more or less they give on average than people on BoardGameGeek, and where the difference is largest, from one point on. This needs three of their games with a score there.

#### Scenario: Milder
- **WHEN** Anna gave three games 9, and people on BoardGameGeek gave them 7, 8 and 7.5
- **THEN** she reads that she gives 1.5 points more on average, with the largest difference first

### Requirement: Point to games of the favourite kind
The system SHALL show the owner and friends games on the shelf with their favourite mechanic that they did not rate or play yet.

#### Scenario: More of the same
- **WHEN** dice is the favourite mechanic of Anna, and she never played or rated King of Tokyo, a game with dice
- **THEN** it is shown as not tried yet
