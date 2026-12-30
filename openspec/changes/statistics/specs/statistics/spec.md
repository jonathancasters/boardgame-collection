# Spec Delta

## Purpose

Shows people what their ratings and plays say about them, and the owner what they say about the collection.

## ADDED Requirements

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
The system SHALL show the owner all comparisons, and friends the comparisons with themselves. It compares two people by the average difference between their scores for the base games that both rated, and MUST NOT compare them on fewer than three games.

#### Scenario: Same taste
- **WHEN** Anna and Bram rated the same three games and differ by 1 point on one of them
- **THEN** their difference is 0.3 points

#### Scenario: Too little in common
- **WHEN** two people have two rated games in common
- **THEN** they are not compared

### Requirement: Draw a taste map
The system SHALL place people on a map where a small difference in taste means a short distance, and connect people whose scores differ by 1.5 points or less on average. Below the map, the owner sees the names of people who cannot be compared yet, and a friend sees only whether they are missing themselves.

#### Scenario: Two groups
- **WHEN** Anna and Bram agree, Cato and Daan agree, and the two pairs do not
- **THEN** each pair stands close together and is connected, far from the other pair

#### Scenario: Someone who never rated
- **WHEN** the owner added someone only as a player, and a friend opens the statistics
- **THEN** the friend does not see that name

#### Scenario: Not enough ratings
- **WHEN** fewer than three people can be compared
- **THEN** the page explains what is still needed instead of showing a map

### Requirement: Show how close a comparison is
The system SHALL show, for people who rated one or two of the same games, how many games they have in common and how many they need. The owner sees this for everyone, and friends only for themselves.

#### Scenario: One game in common
- **WHEN** Anna and the owner both rated only one game that is the same
- **THEN** both see that they have 1 of the 3 games they need

### Requirement: Show where opinions differ
The system SHALL show the owner the games on which the owner's rating and the friends' average differ most, and the average score of each person who rated at least three games, with the strictest first.

#### Scenario: Biggest difference
- **WHEN** the owner rates a game 9 and friends rate it 4 on average
- **THEN** it is listed before a game where they differ by 2 points

### Requirement: Compare complexity with how complex games felt
The system SHALL show the owner, for each game with a known complexity and at least one answer, the average answer next to that complexity, with the biggest difference first. Easy counts as 1.5, normal as 2.5, hard as 3.5 and extreme as 4.5.

#### Scenario: More complex than it looks
- **WHEN** a game has complexity 2.0 and two people say it felt hard
- **THEN** the page shows 3.5 next to 2.0

### Requirement: Show what the collection offers
The system SHALL show the owner how many games suit each number of players at each complexity level, and how many games there are per main mechanic.

#### Scenario: Gap
- **WHEN** no hard game supports 6 players
- **THEN** the page shows 0 for hard games with 6 players
