## ADDED Requirements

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
