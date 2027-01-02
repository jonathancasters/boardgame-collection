## ADDED Requirements

### Requirement: Show how the group did before
The system SHALL show with each game from the shelf on the list who won it last and who won it most often, of the owner and everyone who did not say no. A play counts when at least two of them played it. Who won most often follows the same rules as on the page of the game. A game that is played together shows how often this group beat it. Nothing is shown when the group has no result for that game, or for a game that a guest brings.

#### Scenario: Revenge
- **WHEN** the owner, Anna and Bram come, Bram won Azul twice against Anna, and Anna won it last
- **THEN** Azul says that, of you, Anna won last and Bram won most often

#### Scenario: Other people
- **WHEN** Cato won Azul last week against Daan, and neither of them comes
- **THEN** that does not count

#### Scenario: Winner who is not there
- **WHEN** Cato won Azul last against Anna and Bram, and only Anna and Bram come
- **THEN** Azul names who of Anna and Bram won last

#### Scenario: Stays at home
- **WHEN** Bram says that he does not come
- **THEN** his wins are not in the history any more

### Requirement: Never tell who lost
The system SHALL show friends only the history of plays they joined when at most three people come, because with so few it would tell who lost.

#### Scenario: Three people
- **WHEN** the owner won Azul from Anna, and only Anna and Bram come
- **THEN** Anna sees that, and Bram does not

### Requirement: Look back on the evening
The system SHALL show on the page of a game night, from that day on, which games were played and who won them. A play belongs to the evening when it has the same day and at least two people who did not say no. A game that is not on the shelf or the list of that evening is only shown to who played it. Places, scores and who did not win are only for who was at that table, and for the owner.

#### Scenario: The morning after
- **WHEN** Anna won Heat and Bram won Azul on Friday
- **THEN** everyone who was invited sees both on the page of that evening
