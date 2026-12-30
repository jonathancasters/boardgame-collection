# play-journal Specification

## Purpose

Gives the owner a personal view of what he played in a year, also when the game belongs to someone else.

## Requirements

### Requirement: Log a play of someone else's game
The system SHALL let the owner log a play of a game that is not on the shelf, with only its name. Where it was played, a BGG number, the date, the number of plays and other players are optional. The place belongs to the play, so the same game can be played at different places. The owner is always one of the players. Plays before 1 January 2027 and in the future are refused, as for games on the shelf.

#### Scenario: Game night at a friend's
- **WHEN** the owner logs a play of Heat today at Bram's
- **THEN** the journal shows one play of Heat today, at Bram's

#### Scenario: Played there again
- **WHEN** the owner logs a second play and types a name that is already in the journal
- **THEN** that game is offered, and it then shows two plays

#### Scenario: Game is on the shelf
- **WHEN** the owner types the name of a game that is on the shelf
- **THEN** that game is offered, so the play counts for the owner's own game. The same goes for a game that he sold

### Requirement: Log a play from anywhere
The system SHALL let the owner log a play without opening a game first, by typing its name or its address on BoardGameGeek. The owner is chosen as a player from the start.

#### Scenario: Quick log
- **WHEN** the owner types the name of a game on the shelf and saves
- **THEN** one play of today is logged for that game, with the owner as a player, and the owner can undo it

#### Scenario: Expansion
- **WHEN** the owner types the name of an expansion on the shelf
- **THEN** the play counts for its base game, with that expansion

### Requirement: Score a game of someone else
The system SHALL let the owner give a game that is not on the shelf a score from 1 to 10. Friends MUST NOT see it as long as the game is not on the shelf.

#### Scenario: Worth buying
- **WHEN** the owner gives Heat an 8
- **THEN** the journal shows that 8 with Heat, and friends see it nowhere

### Requirement: Keep other people's games off the shelf
The system SHALL keep games that the owner does not own out of the shelf, its totals and the statistics of the collection, and MUST NOT show them to friends.

#### Scenario: Friend looks around
- **WHEN** the owner logged a play of Heat at Bram's, and a friend searches the shelf for Heat
- **THEN** nothing is found

### Requirement: Look back on a year
The system SHALL show the owner, on a page apart from the shelf, all games that he played in a year with the number of plays and the last date, most played first. It shows how many different games and plays that were, and which of them he does not own now. Expansions do not count as games of their own.

#### Scenario: This year
- **WHEN** the owner played Azul from the shelf three times and Heat at Bram's once in 2027
- **THEN** the journal of 2027 shows 2 games and 4 plays, with Azul first and Heat marked as not owned

#### Scenario: Without the owner
- **WHEN** a play of a game on the shelf has players, and the owner is not one of them
- **THEN** it does not count in the journal

#### Scenario: Nobody chosen
- **WHEN** a play of a game on the shelf was logged without players
- **THEN** it counts in the journal, because the owner logged it without saying who played

#### Scenario: Another year
- **WHEN** the owner chooses 2027 in January 2028
- **THEN** the journal shows the plays of 2027

### Requirement: Move a game out of the journal
The system SHALL let the owner put a game from the journal on the want list, or on the shelf when he buys it. Its plays MUST stay with the game.

#### Scenario: Wants it too
- **WHEN** the owner puts Heat on the want list
- **THEN** it is on the want list, the journal still shows its plays, and they stay with the game when it arrives

#### Scenario: Bought it
- **WHEN** the owner played Heat twice at Bram's and then adds it to the shelf from the journal
- **THEN** Heat stands on the shelf with its two plays and the owner's score, also for friends, who do not see where those plays were

#### Scenario: Bought it in another way
- **WHEN** Heat is in the journal, and the owner adds a new game with the same name or BGG number to the shelf
- **THEN** it is the same game, with its plays. Two games with a different BGG number are never the same

### Requirement: Correct the journal
The system SHALL let the owner change or delete a play in the journal. A game that is not on the shelf leaves the journal with its last play.

#### Scenario: Wrong evening
- **WHEN** the owner deletes the only play of Heat
- **THEN** Heat is gone from the journal
