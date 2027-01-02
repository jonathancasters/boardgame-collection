## MODIFIED Requirements

### Requirement: Show play information
The system SHALL show the play count and last played date to the owner and friends. Friends also see how often they joined a game themselves, and who won. Who else played MUST be shown to the owner only, and to who played along.

#### Scenario: Friend views a game
- **WHEN** a friend opens a game page
- **THEN** they see the play count, the last played date and who won, but not who else played

#### Scenario: Friend joined
- **WHEN** a friend who was a player in 2 of 5 plays opens that game
- **THEN** they see that it was played 5 times and that they joined 2 times
