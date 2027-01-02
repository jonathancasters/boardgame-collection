## ADDED Requirements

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

## MODIFIED Requirements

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
