# ratings Specification

## Purpose

Collects opinions on each game from the owner and friends, and shows them so that the owner's own view stays clearly separate.

## Requirements

### Requirement: Rate a game
The system SHALL let the owner and friends give a game a whole number from 1 to 10. A rating means the person has played the game, even when no play is logged.

#### Scenario: Quick rating
- **WHEN** a friend chooses 8 on a game page and saves
- **THEN** the rating is stored under their name

#### Scenario: Invalid score
- **WHEN** a score of 11 is submitted
- **THEN** it is refused and nothing is stored

### Requirement: Explain what a score means
The system SHALL give each score from 1 to 10 a short meaning in words, about how much someone wants to play the game again. It SHALL group the scores in pairs, from bad to top, each with a face. One tap on a number is enough to choose a score.

#### Scenario: Read the meaning
- **WHEN** a friend chooses 8
- **THEN** they read that it is very good, and that they would suggest playing it themselves

#### Scenario: See the scale at a glance
- **WHEN** a friend opens a game they have not rated
- **THEN** they see five faces from bad to top, each above its two numbers

### Requirement: Add a comment
The system SHALL accept an optional comment of at most 1,000 characters with a score, and MUST refuse a comment without a score.

#### Scenario: Comment only
- **WHEN** a friend writes a comment without choosing a score
- **THEN** it is not saved, the text is kept in the form, and a score is asked for

### Requirement: One rating per person
The system SHALL keep one rating per person per game. The form MUST start with the person's current score and comment.

#### Scenario: Change of mind
- **WHEN** a friend who rated a game 6 with a comment changes only the score to 8
- **THEN** the game shows one rating of 8 from that friend, with the same comment

### Requirement: Manage only your own rating
The system SHALL let people change or remove only their own rating.

#### Scenario: Someone else's rating
- **WHEN** a friend tries to change another person's rating
- **THEN** it is refused

### Requirement: Show the owner separately
The system SHALL show the owner's rating first and on its own, and the friends' average with one decimal and the number of ratings. The average MUST NOT include the owner.

#### Scenario: Average
- **WHEN** the owner rates 9 and two friends rate 6 and 7
- **THEN** the page shows 9 for the owner and 6.5 from 2 friends

#### Scenario: No friends yet
- **WHEN** only the owner has rated
- **THEN** no average is shown

### Requirement: Show every rating
The system SHALL show the owner and friends each rating with the person's name and comment.

#### Scenario: Read opinions
- **WHEN** a friend opens a game that two others rated
- **THEN** they see both names, scores and comments

### Requirement: Say how complex a game felt
The system SHALL let people optionally say with their rating of a base game whether it felt easy, normal, challenging or hard. Only that person and the owner can see the answer.

#### Scenario: More complex than expected
- **WHEN** a friend rates a game 7 and says it felt hard
- **THEN** both are stored, and the form shows them again the next time

#### Scenario: Skip the question
- **WHEN** a friend saves a rating without an answer
- **THEN** the rating is stored

#### Scenario: Other friends
- **WHEN** another friend opens that game
- **THEN** they see the rating, but not how complex it felt

### Requirement: Rate an expansion
The system SHALL let people rate an expansion on the base game page. That rating means how good the game is with the expansion, and MUST NOT change the base game's rating.

#### Scenario: Compare
- **WHEN** a base game and its expansion are both rated
- **THEN** the page shows the owner's rating and the friends' average for each, side by side

### Requirement: Keep ratings after access ends
The system SHALL keep and count the ratings of a friend whose access was removed, and let the owner delete them.

#### Scenario: Friend leaves
- **WHEN** the owner removes a friend's access
- **THEN** their ratings stay visible and stay in the average until the owner deletes them

### Requirement: Sort by rating
The system SHALL let people sort the collection by the owner's rating or the friends' average, highest first, with unrated games last.

#### Scenario: Unrated games
- **WHEN** a friend sorts by the friends' average
- **THEN** games without a friend rating come last

### Requirement: Keep the form out of the way
The system SHALL show the rating form of a base game at once to a person who did not rate it yet. To a person who did, it SHALL show the scores, and the form only when they ask to change their rating.

#### Scenario: Not rated yet
- **WHEN** a friend opens a game that only others rated
- **THEN** the form is open

#### Scenario: Rated before
- **WHEN** a friend opens a game that they rated
- **THEN** they see the scores, and one tap opens the form with their rating

#### Scenario: Mistake while changing
- **WHEN** a friend changes their rating and something needs a correction
- **THEN** the form is open, with what they typed
