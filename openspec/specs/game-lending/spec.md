# game-lending Specification

## Purpose

Remember who has which game, so that every game comes home again. Friends see that a game is away, and only who has it sees that they do.

## Requirements

### Requirement: Lend a game
The system SHALL let the owner note who has a base game on the shelf, and since which day. That is a friend in the app, or the name of someone else. Its expansions go along. Lending it again replaces who has it.

#### Scenario: To a friend
- **WHEN** the owner lends Azul to Bram today
- **THEN** the page of Azul says that Bram has it since today

#### Scenario: To someone who is not in the app
- **WHEN** the owner lends Azul to "Aunt Rita"
- **THEN** the page of Azul says that Aunt Rita has it

#### Scenario: Nobody chosen
- **WHEN** the owner saves without a person or a name
- **THEN** the app asks who gets the game, and nothing changes

#### Scenario: Still to come
- **WHEN** the owner chooses a day in the future
- **THEN** the app refuses it

### Requirement: Take a game back
The system SHALL let the owner note that a lent game is back. A game that is sold is no longer lent.

#### Scenario: Back home
- **WHEN** the owner notes that Azul is back
- **THEN** nothing says any more that it is lent

#### Scenario: Sold to the borrower
- **WHEN** the owner marks a lent game as sold
- **THEN** it leaves the list of lent games

### Requirement: See what is away
The system SHALL show the owner a list of all lent games, with who has them and since when, the longest away first. The shelf shows everyone which games are away.

#### Scenario: Who has my games
- **WHEN** Bram has Azul since May and Aunt Rita has Root since March
- **THEN** the owner sees Root first, and both names

### Requirement: Keep the borrower private
The system SHALL show friends only that a game is lent, not to whom or since when. Only the borrower sees that they have it themselves, and since when. After signing in, the shelf starts with the games that they still have to give back.

#### Scenario: Another friend looks
- **WHEN** Bram has Azul, and Anna opens it
- **THEN** she sees that it is lent out, without his name

#### Scenario: Reminder for the borrower
- **WHEN** Bram signs in, or opens the game he borrowed
- **THEN** he sees that he still has it, and since when

#### Scenario: Given back
- **WHEN** the owner notes that Bram gave Azul back
- **THEN** Bram no longer sees that he has to give it back
