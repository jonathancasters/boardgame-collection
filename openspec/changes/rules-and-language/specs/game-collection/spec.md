## ADDED Requirements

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
