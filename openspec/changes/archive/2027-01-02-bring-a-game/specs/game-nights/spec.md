## ADDED Requirements

### Requirement: Bring your own game
The system SHALL let a friend who is invited and did not say no put up to three games of their own on the list, and take them off again. Everyone who is invited sees who brings it, and votes for it like for any other game. These games do not count for the eight games of the owner. They are not shown while that friend does not come. Outside the game night, friends never see such a game.

#### Scenario: Bram brings Heat
- **WHEN** Bram brings Heat, and Anna votes for it
- **THEN** Heat comes first, and everyone who is invited sees that Bram brings it

#### Scenario: Stays at home
- **WHEN** Bram says that he does not come after all
- **THEN** Heat is no longer on the list

#### Scenario: Jonathan has it already
- **WHEN** Anna wants to bring Azul, and it stands on the shelf
- **THEN** the app says so, and suggests to ask the owner to put it on the list

#### Scenario: What Jonathan thinks of it
- **WHEN** the owner played Heat somewhere else and gave it a 3, and Bram brings Heat
- **THEN** the guests see neither the score nor the plays

#### Scenario: One is enough
- **WHEN** Bram brings Heat, and Anna wants to bring it too
- **THEN** the app says that somebody else brings it

#### Scenario: Played his game
- **WHEN** the owner logs a play of Heat from the list
- **THEN** the name, the day and who came are filled in, and the play goes to the journal
