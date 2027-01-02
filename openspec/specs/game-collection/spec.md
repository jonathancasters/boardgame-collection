# game-collection Specification

## Purpose

Keeps one reliable list of the owned games and expansions, described in a way that makes them easy to find and compare.

## Requirements

### Requirement: Add a game by hand
The system SHALL let the owner add a game with a name and one main mechanic. Player count, playtime, complexity, BGG number and tags are optional.

#### Scenario: Add with the minimum
- **WHEN** the owner saves a game with a name and a main mechanic
- **THEN** the game appears in the collection as owned

#### Scenario: Missing main mechanic
- **WHEN** the owner saves a game without a main mechanic
- **THEN** the game is not saved and the form asks for one

### Requirement: Check entered values
The system SHALL accept a complexity from 1 to 5, and refuse a minimum player count above the maximum and a playtime below 1 minute.

#### Scenario: Players the wrong way round
- **WHEN** the owner enters 5 to 2 players
- **THEN** the game is not saved, the form explains why, and the other values are kept

### Requirement: Prevent duplicate BGG numbers
The system SHALL refuse a second game with the same BGG number.

#### Scenario: Same number twice
- **WHEN** the owner saves a game with a BGG number that already exists
- **THEN** the game is not saved and the form links to the existing one

### Requirement: Link to BGG
The system SHALL show a link to the BoardGameGeek page of every game that has a BGG number.

#### Scenario: Game with a number
- **WHEN** a friend opens a game with a BGG number
- **THEN** the page links to that game on BoardGameGeek

### Requirement: Show complexity as a level
The system SHALL show the exact complexity with its level: under 2 is easy, from 2 up to and including 3 is normal, above 3 up to and including 4 is challenging, and above 4 is hard.

#### Scenario: Boundary value
- **WHEN** a game has complexity 3.0
- **THEN** it is shown as 3.0, normal

#### Scenario: No complexity known
- **WHEN** a game has no complexity
- **THEN** it is shown as unknown

### Requirement: Manage mechanics and tags
The system SHALL let the owner add and rename main mechanics and "good for" tags, and MUST refuse to delete one that is in use.

#### Scenario: Delete a mechanic in use
- **WHEN** the owner deletes a mechanic that a game uses
- **THEN** it is kept and the owner sees how many games use it

### Requirement: Name mechanics and tags in both languages
The system SHALL let the owner give each mechanic and tag an English and a Dutch name, and MUST show the available name when the other is missing.

#### Scenario: Only one name filled in
- **WHEN** a tag has only a Dutch name and someone uses the app in English
- **THEN** the Dutch name is shown

### Requirement: Explain mechanics
The system SHALL explain in one or two sentences what each main mechanic means, on the page of a game and on a page with all mechanics that the owner and friends can open. That page also explains what the "good for" labels mean. The owner can change these explanations in both languages. When one language is missing, the other is shown.

#### Scenario: Unknown word
- **WHEN** a friend opens a game with drafting as its main mechanic
- **THEN** the page explains what drafting means

#### Scenario: All mechanics
- **WHEN** a friend opens the page with mechanics
- **THEN** they see each explanation, with the number of games on the shelf and a way to see those games

#### Scenario: Good for what
- **WHEN** a friend wonders what "just the two of us" means
- **THEN** the same page says that such a game is really good with two, and shows those games

#### Scenario: Own words
- **WHEN** the owner changes an explanation
- **THEN** friends see the new text

### Requirement: Link expansions to a base game
The system SHALL let the owner add an expansion, by name only if they wish, to a base game. Expansions appear on the base game page and MUST NOT count in collection totals.

#### Scenario: Expansion in totals
- **WHEN** the collection holds one base game with two expansions
- **THEN** the total shows one game

#### Scenario: Expansion of an expansion
- **WHEN** the owner tries to add an expansion to an expansion
- **THEN** it is not saved

### Requirement: Track ownership status
The system SHALL let the owner mark a game as owned, for sale or sold. Totals count owned and for-sale games. Selling a base game MUST also mark its expansions as sold unless the owner chooses otherwise.

#### Scenario: Sell a game
- **WHEN** the owner marks a game as sold
- **THEN** it leaves the default list, and the owner can still find it by filtering on sold

### Requirement: Hide sale plans from friends
The system SHALL show friends a for-sale game as an ordinary owned game, and show for a sold game only that it is no longer in the collection.

#### Scenario: For sale
- **WHEN** a friend opens a game that is for sale
- **THEN** nothing on the page says it is for sale

#### Scenario: Sold
- **WHEN** a friend opens the address of a sold game
- **THEN** they see that it is no longer in the collection

### Requirement: Delete a mistake
The system SHALL let the owner delete a game only while it has no ratings, plays or expansions.

#### Scenario: Game in use
- **WHEN** the owner tries to delete a game with an expansion
- **THEN** it is kept and the owner is offered to mark it as sold

### Requirement: Search and filter the collection
The system SHALL let the owner and friends search by name and filter by mechanic, complexity level, player count, playing time and tags. A game fits the time when even its longest playtime does. The list shows base games. A game is found by its main mechanic and by its extra ones.

#### Scenario: Combine filters
- **WHEN** a friend filters on 4 players and normal complexity
- **THEN** only normal games that support 4 players are listed

#### Scenario: Search for an expansion
- **WHEN** a friend searches for the name of an expansion
- **THEN** its base game is listed

#### Scenario: Several tags
- **WHEN** a friend chooses two tags
- **THEN** only games with both tags are listed

#### Scenario: Unknown value
- **WHEN** a game has no player count and a friend filters on 4 players
- **THEN** that game is not listed

#### Scenario: Nothing found
- **WHEN** no game matches the filters
- **THEN** a message says so and offers to clear the filters

#### Scenario: Drafting too
- **WHEN** Everdell has worker placement as its main mechanic and drafting as an extra one, and a friend filters on drafting
- **THEN** Everdell is listed

#### Scenario: Only an hour left
- **WHEN** a friend filters on at most 60 minutes, Everdell takes 40 to 60 minutes and Root 60 to 90
- **THEN** Everdell is listed, and Root and games without a playtime are not

### Requirement: Arrange the shelf
The system SHALL divide the shelf by complexity level, from easy to hard, with games of unknown complexity last and games on each part sorted by name. People can choose one undivided list instead, sorted by name, by rating or by number of plays.

#### Scenario: Open the shelf
- **WHEN** a friend opens the collection
- **THEN** easy, normal, challenging and hard games each stand under their own heading, and levels without games are left out

#### Scenario: Most played
- **WHEN** a friend sorts by number of plays
- **THEN** all games are in one list with the most played first and games that were never played last

### Requirement: Show the essentials on the shelf
The system SHALL show with each game on the shelf, as far as known, the owner's rating, the friends' average, the player count, the complexity level and the number of plays. The shelf MUST explain what each symbol means, and name the owner at the owner's rating.

#### Scenario: At a glance
- **WHEN** a friend looks at a game that is rated, played and fully described
- **THEN** they see all five facts without opening the game

### Requirement: Give a playtime as a range
The system SHALL let the owner give a game a shortest and a longest playtime in minutes, and show both to everyone. When the owner gives only one of them, the game always takes that long.

#### Scenario: From and up to
- **WHEN** the owner gives Everdell a playtime of 40 to 80 minutes
- **THEN** its page shows 40 to 80 minutes

#### Scenario: One number
- **WHEN** the owner fills in only 45 minutes, as shortest or as longest playtime
- **THEN** the page shows 45 minutes

#### Scenario: Playtime the wrong way round
- **WHEN** the owner enters 80 to 40 minutes
- **THEN** the game is not saved, the form explains why, and what was typed is kept

#### Scenario: Known before
- **WHEN** a game got a playtime of 45 minutes before ranges existed
- **THEN** it still takes 45 minutes

### Requirement: Describe a game
The system SHALL let the owner give a game or an expansion a short description of at most 500 characters, and show it to everyone who can see that game. It is optional, and shown as the owner wrote it in either language.

#### Scenario: What was this about?
- **WHEN** the owner described Everdell as "Build a city of critters", and a friend opens Everdell
- **THEN** the friend reads that description

#### Scenario: Describe an expansion
- **WHEN** the owner described an expansion, and a friend opens its base game
- **THEN** the description stands with that expansion

#### Scenario: Without a description
- **WHEN** a game has no description
- **THEN** its page shows no empty place for it

#### Scenario: Too long
- **WHEN** the owner enters more than 500 characters
- **THEN** the game is not saved, the form explains why, and the text is kept

#### Scenario: Remind the owner
- **WHEN** a game with a description is suggested to the owner
- **THEN** the suggestion shows it

### Requirement: Add extra mechanics
The system SHALL let the owner give a game or expansion up to three extra mechanics next to its main one, and show them to everyone on the page of the game. The main mechanic stays the only one that counts in statistics. A mechanic that is an extra one of a game is in use, so it cannot be deleted.

#### Scenario: More than one thing
- **WHEN** the owner gives Everdell, a worker placement game, drafting as an extra mechanic
- **THEN** its page shows worker placement as the main mechanic, and drafting as an extra one

#### Scenario: Too many
- **WHEN** the owner chooses four extra mechanics
- **THEN** the game is not saved, the form explains why, and what was chosen is kept

#### Scenario: The same twice
- **WHEN** the owner chooses drafting as the main and as an extra mechanic
- **THEN** the game has drafting as its main mechanic only

#### Scenario: Delete an extra mechanic
- **WHEN** the owner deletes a mechanic that is only used as an extra one
- **THEN** it is kept and the owner sees how many games use it

#### Scenario: Change something else
- **WHEN** the owner corrects the name of a game with three extra mechanics
- **THEN** the game still has all three

#### Scenario: Count the main mechanic
- **WHEN** the only game is a worker placement game with drafting as an extra mechanic
- **THEN** the statistics count worker placement once, and do not count drafting

### Requirement: Order expansions
The system SHALL let everybody order the expansions of a game by name, by times played with the most played first, or by the rating of the owner with the highest first. They stand by name until somebody chooses. Expansions that were never played or rated come last, and equal ones stand by name. A game with fewer than two expansions offers no choice.

#### Scenario: Most played expansions
- **WHEN** Carcassonne has Abbey played once, Inns played three times and Traders never, and a friend chooses most played
- **THEN** they see Inns, Abbey, Traders

#### Scenario: Rating of the owner
- **WHEN** the owner gave Traders a 9 and Abbey a 7, and did not rate Inns
- **THEN** in order of the owner's rating they stand as Traders, Abbey, Inns

#### Scenario: Rate in between
- **WHEN** a friend rates an expansion while the most played stand first
- **THEN** the most played still stand first after saving

#### Scenario: One expansion
- **WHEN** a game has one expansion
- **THEN** there is nothing to choose

### Requirement: Start with a short list of labels
The system SHALL offer a short list of mechanics and "good for" labels from the start, with a name and an explanation in both languages. A better list in a new version MUST NOT change what the owner renamed or explained himself, and MUST NOT take a label away from a game.

#### Scenario: First time
- **WHEN** the owner opens the labels of a new collection
- **THEN** there are 17 mechanics and 7 "good for" labels, each explained in English and Dutch

#### Scenario: Own labels
- **WHEN** a new version has better labels, and the owner renamed "Dice" and uses "Experts" for a game
- **THEN** his name for dice stays, and so does "Experts"

### Requirement: Compare games by what they are
The system MUST NOT see games as alike, or call it a favourite mechanic, because the main mechanic is "Other".

#### Scenario: Nothing in common
- **WHEN** Dixit and Jenga both have "Other" as their main mechanic, and Anna loves both
- **THEN** they do not look alike, and "Other" is not her favourite mechanic

### Requirement: Show the best number of players
The system SHALL show on the page of a game with how many players it is best, and with how many it is less fun, according to BoardGameGeek. When the shelf is filtered on a number of players, the games that are best with that number are marked.

#### Scenario: Box says two to four
- **WHEN** Azul is for 2 to 4 players, and people on BoardGameGeek like it best with 2 or 3 and advise against 4
- **THEN** its page says that it is best with 2–3 and less fun with 4

#### Scenario: Three at the table
- **WHEN** a friend filters on 3 players, and Azul is best with 3
- **THEN** the shelf says so with Azul

### Requirement: Keep a rules video
The system SHALL let the owner keep the address of a rules video with a game or an expansion, and let everyone who can see that game open it. It is optional. The form helps to find one.

#### Scenario: Forgot how it goes
- **WHEN** the owner filled in a video for Azul, and a friend opens Azul
- **THEN** the friend can watch that video

#### Scenario: Not an address
- **WHEN** the owner fills in something that is not a web address
- **THEN** the game is not saved, and the form says what it needs

### Requirement: Say in which language a box is
The system SHALL let the owner say that a game or an expansion is in Dutch, in English or in both, show this to everyone who can see that game, and let them filter the shelf on it. It is optional. The filter looks at the base game. A game without a language is not found with it.

#### Scenario: In which language
- **WHEN** Azul is in Dutch and English and Root in English, and a friend filters on Dutch
- **THEN** only Azul is listed
