# game-suggestions Specification

## Purpose

Helps the owner choose a game for the people who come to play, so that they enjoy it and get to know many different games.

## Requirements

### Requirement: Say who plays along
The system SHALL let the owner choose who is at the table: people in the app, and a number of others who are not in it. The owner is chosen from the start, and at least one person must be. Only the owner can ask for suggestions, because they show who played what.

#### Scenario: Four at the table
- **WHEN** the owner chooses Anna and Bram, and one person who is not in the app
- **THEN** every suggestion suits four players

#### Scenario: Nobody chosen
- **WHEN** the owner chooses nobody
- **THEN** the app asks who plays along

#### Scenario: Friend asks for suggestions
- **WHEN** a friend opens the suggestions
- **THEN** they are refused

### Requirement: Suggest only what can be played
The system SHALL suggest only base games on the shelf that suit the number of players, and the time and highest complexity if the owner gives those. A game fits the time when even its longest playtime does. An expansion on the shelf can make a game suit more or fewer players, and is then named. A game that lacks one of the facts that were asked for is not suggested, but listed so that the owner can complete it. Sold games and games of others are never suggested.

#### Scenario: Five players
- **WHEN** five people play, Azul is for 2 to 4 players and Codenames for 2 to 8
- **THEN** Codenames can be suggested and Azul cannot

#### Scenario: Room for one more
- **WHEN** five people play, Everdell is for 1 to 4 players and its expansion on the shelf for 1 to 6
- **THEN** Everdell can be suggested, together with that expansion

#### Scenario: Short evening
- **WHEN** the owner asks for at most 60 minutes and nothing harder than normal
- **THEN** no longer or more complex game is suggested

#### Scenario: Might take too long
- **WHEN** the owner asks for at most 60 minutes, and a game takes 45 to 90
- **THEN** it is not suggested

#### Scenario: Unknown number of players
- **WHEN** nobody filled in for how many players Root is
- **THEN** Root is not suggested, and the page says that this is missing

### Requirement: Expect who will like it
The system SHALL expect of each person at the table what score they would give a game. Their own score counts when they gave one. Otherwise it is a guess, shown as a guess, from three things: how high they usually score, their scores for games that look like it, and the scores of others, where someone with the same taste counts more. Games look alike when they share the main mechanic, tags and complexity. Sharing another mechanic counts too, but less.

#### Scenario: Looks like a favourite
- **WHEN** Anna gave two worker placement games a 9 and two party games a 4, and she knows neither of two other games
- **THEN** the other worker placement game is suggested before the other party game

#### Scenario: Same taste
- **WHEN** Anna agrees with Bram and disagrees with Cato about many games, Bram gave Root a 9 and Cato gave Azul a 9
- **THEN** Anna is expected to like Root more than Azul

#### Scenario: Shares an extra mechanic
- **WHEN** a game has drafting as its main mechanic, a second one has it as an extra mechanic, and a third one does not have it
- **THEN** the first looks more like the second than like the third

#### Scenario: Only an extra in common
- **WHEN** Anna loves Everdell, a worker placement game with some drafting, and Blood Rage is an area control game with some drafting
- **THEN** Blood Rage is not said to look like Everdell

### Requirement: Please the whole table
The system SHALL prefer a game that everyone likes to a game that some love and others do not. A game that someone at the table gave 3 or lower is not suggested, but listed as such.

#### Scenario: Loved by both
- **WHEN** Anna and Bram both gave Azul a 9 and Root a 6
- **THEN** Azul is suggested before Root

#### Scenario: Nobody bored
- **WHEN** Anna and Bram both gave Azul an 8, and gave Root a 10 and a 6
- **THEN** Azul is suggested before Root

#### Scenario: Somebody would hate it
- **WHEN** Anna gave Root a 10 and Bram gave it a 3
- **THEN** Root is not suggested to them

### Requirement: Let a game rest
The system SHALL let a game rest for everyone who played it: 2 weeks for who gives it a 9 or 10, a month for an 8, two months for a 6 or 7, and four months for less. For who gave no score, the expected score counts. A game that rests for more than half of the people at the table is not suggested, and the page shows until when. When it rests for fewer people, it moves down the list. A play that was logged without players was played by the owner.

#### Scenario: Played last week
- **WHEN** Anna and Bram gave Azul a 7 and played it last week
- **THEN** Azul is not suggested to them, and the page shows when it is again

#### Scenario: They love it
- **WHEN** Anna and Bram gave Azul a 9 and played it three weeks ago
- **THEN** Azul is suggested to them again

#### Scenario: Other people
- **WHEN** the owner played Azul with Anna yesterday, and now plays with Bram and Cato
- **THEN** Azul can be suggested

### Requirement: Bring variety
The system SHALL prefer games that people at the table played less often in the past year. Games that are equally good take turns from day to day.

#### Scenario: Equally good
- **WHEN** Anna likes two games equally, and played one of them five times this year, and the other never
- **THEN** the other one is suggested first

### Requirement: Suggest something new
The system SHALL show, besides the best suggestion, games that the table knows and games that are new to it: at most six together, and at most three known ones. A game is new to someone who never played it, as far as was logged, and never gave it a score. It is new to the table when it is new to everyone but the owner, who can explain it.

#### Scenario: Something new
- **WHEN** Anna and Bram know ten games that suit them, and only the owner knows two others
- **THEN** both of those are suggested as something new to the three of them

### Requirement: Explain and play
The system SHALL give the reasons with each suggestion: what each person thinks or probably thinks of it, for whom it is new, which favourite it looks like, and when the table last played it. The owner can log a play from a suggestion, with the same people already chosen.

#### Scenario: Reasons
- **WHEN** Root is suggested because Anna loves Everdell, which looks like it, and it is new to her
- **THEN** the suggestion says both

#### Scenario: We play this one
- **WHEN** the owner picks a suggestion for Anna and Bram
- **THEN** they can log the play with Anna and Bram already chosen

#### Scenario: Nothing suits
- **WHEN** no game on the shelf suits the table
- **THEN** the page says so, and what the owner can change. If a game only rests, the page says from when it can be played

### Requirement: Leave out what is lent
The system SHALL not suggest a game that is lent out, but list it with who has it. When that person is at the table, the game can be suggested, with the reminder to bring it.

#### Scenario: Somebody else has it
- **WHEN** Bram has Azul, and the owner plays with Anna
- **THEN** Azul is not suggested, and the page says that Bram has it

#### Scenario: The borrower comes along
- **WHEN** Bram has Azul, and the owner plays with Bram
- **THEN** Azul can be suggested, and the page says to ask Bram to bring it

### Requirement: Prefer what somebody asked for
The system SHALL suggest a game sooner when people at the table marked it as one they want to play, and name them. For them it does not rest, even if they played it recently, and their own low score does not keep it away.

#### Scenario: Asked for
- **WHEN** Anna is a bit fonder of Azul than of Root, but wants to play Root
- **THEN** Root is suggested first, and the reason is that Anna wants to play it

#### Scenario: Not with other people
- **WHEN** Cato wants to play Root, and Cato is not at the table
- **THEN** that does not change the suggestions

#### Scenario: Again already
- **WHEN** Anna and Bram played Root yesterday, and Anna wants to play it again
- **THEN** Root can be suggested to them

### Requirement: Prefer a good number of players
The system SHALL suggest a game sooner when it is best with this number of players according to BoardGameGeek, and later when most people there would not play it with this number. It says so with the suggestion. When an expansion is needed for this number, this does not count.

#### Scenario: Best with two
- **WHEN** two people like Azul and Coup equally, and Azul is best with two
- **THEN** Azul is suggested first

#### Scenario: Just the two of us
- **WHEN** the owner asks for a game for two, and Azul is best with two
- **THEN** the suggestion says so, and names BoardGameGeek

#### Scenario: Needs an expansion
- **WHEN** Everdell only suits this number with an expansion
- **THEN** nothing is said about the number of players
