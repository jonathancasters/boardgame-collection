## ADDED Requirements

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
