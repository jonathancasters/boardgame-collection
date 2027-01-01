# playtimes Specification

## Purpose

Learns how long games take with this group, because that is often something else than the box says.

## ADDED Requirements

### Requirement: Time a game
The system SHALL let the owner start a stopwatch for a game from a game night of today or yesterday, or from the page of the game. One game can run at a time, and it keeps running when the phone is closed. Only the owner sees it.

#### Scenario: Time it on a game night
- **WHEN** Anna said yes, and the owner starts the stopwatch for Heat and stops it 72 minutes later
- **THEN** the form for a play of Heat opens, with 72 minutes, the day it started, the owner and Anna

#### Scenario: Saved
- **WHEN** the owner saves that play with its time
- **THEN** the stopwatch is free for the next game

#### Scenario: Stopped too early
- **WHEN** the owner stopped the stopwatch and finds out that the game is not over
- **THEN** it goes on as if it was never stopped

#### Scenario: Forgotten
- **WHEN** the stopwatch ran for more than a day
- **THEN** the form opens without a time

#### Scenario: Started by mistake
- **WHEN** the owner throws the measurement away
- **THEN** no play is saved

### Requirement: Know how long a game takes with this group
The system SHALL show on the page of a game how long it takes on average for each number of players that was measured. The first play of a game does not count, because the group is learning it then. A play without players does not count either, and neither does one from which a friend was removed completely. A time can also be typed with a play.

#### Scenario: First play
- **WHEN** the first play of Heat with 3 took 120 minutes, and the next two 70 and 80
- **THEN** the page says 75 minutes with 3

#### Scenario: More than once in a row
- **WHEN** the group played Love Letter 3 times in 45 minutes
- **THEN** one game counts as 15 minutes

### Requirement: Count with the measured time
The system SHALL use the times that were measured with as many players, from the fastest to the slowest, instead of the playtime on the box: for the length of a game night and for suggestions within a time. Without such a time, the box counts.

#### Scenario: Game night
- **WHEN** the box of Heat says 30 to 60 minutes, this group needed 70 to 80 minutes with 3, and 3 people are expected
- **THEN** the night counts with 70 to 80 minutes

#### Scenario: Suggestion
- **WHEN** the owner asks for at most 60 minutes, and a game of 45 to 90 minutes took this group 50 to 55 with as many players
- **THEN** it can be suggested
