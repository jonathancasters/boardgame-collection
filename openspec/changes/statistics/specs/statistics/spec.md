# Spec Delta

## Purpose

Shows the owner what ratings, plays and the collection say when they are put together.

## ADDED Requirements

### Requirement: Keep statistics for the owner
The system SHALL show the statistics to the owner only.

#### Scenario: Friend opens the statistics
- **WHEN** a friend opens the address of the statistics
- **THEN** access is refused

### Requirement: Count base games in the collection
The system SHALL base the statistics on base games that are in the collection. Plays and ratings of sold games MUST NOT count, except in the number of plays per month.

#### Scenario: Sold game
- **WHEN** a game with the most plays is sold
- **THEN** it leaves the most played games, and its plays still count in their month

### Requirement: Show when games are played
The system SHALL show the number of plays in each of the last 12 months, the most played games, and how often each person played.

#### Scenario: Plays per month
- **WHEN** 3 plays were logged in January and 1 in February
- **THEN** the page shows 3 for January and 1 for February

### Requirement: Show which games wait for a turn
The system SHALL list the games that were not played for the longest time, with games that were never played first. Among equals, the owner's favourites come first.

#### Scenario: Never played
- **WHEN** two games were never played and the owner rated one of them 9
- **THEN** that game is first on the list

### Requirement: Compare taste
The system SHALL compare two people by the average difference between their scores for the base games that both rated, and MUST NOT compare them on fewer than three games.

#### Scenario: Same taste
- **WHEN** Anna and Bram rated the same three games and differ by 1 point on one of them
- **THEN** their difference is 0.3 points

#### Scenario: Too little in common
- **WHEN** two people have two rated games in common
- **THEN** they are not compared

### Requirement: Draw a taste map
The system SHALL place people on a map where a small difference in taste means a short distance, and connect people whose scores differ by 1.5 points or less on average. People who cannot be compared yet are named below the map.

#### Scenario: Two groups
- **WHEN** Anna and Bram agree, Cato and Daan agree, and the two pairs do not
- **THEN** each pair stands close together and is connected, far from the other pair

#### Scenario: Not enough ratings
- **WHEN** fewer than three people can be compared
- **THEN** the page explains what is still needed instead of showing a map

### Requirement: Show where opinions differ
The system SHALL show the games on which the owner's rating and the friends' average differ most, and the average score of each person who rated at least three games, with the strictest first.

#### Scenario: Biggest difference
- **WHEN** the owner rates a game 9 and friends rate it 4 on average
- **THEN** it is listed before a game where they differ by 2 points

### Requirement: Compare weight with how heavy games felt
The system SHALL show, for each game with a weight and at least one answer, the average felt weight next to the weight, with the biggest difference first. Easy counts as 1.5, normal as 2.5, hard as 3.5 and extreme as 4.5.

#### Scenario: Heavier than it looks
- **WHEN** a game has weight 2.0 and two people say it felt hard
- **THEN** the page shows a felt weight of 3.5, which is 1.5 heavier

### Requirement: Show what the collection offers
The system SHALL show how many games suit each number of players at each weight level, and how many games there are per main mechanic.

#### Scenario: Gap
- **WHEN** no hard game supports 6 players
- **THEN** the page shows 0 for hard games with 6 players
