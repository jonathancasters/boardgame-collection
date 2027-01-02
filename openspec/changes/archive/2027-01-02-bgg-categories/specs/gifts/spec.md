## ADDED Requirements

### Requirement: Suggest a fitting gift
The system SHALL put first what the owner wants most of all and what the friend would like to play, judged by the friend’s own ratings. An expansion counts as the game that it belongs to. It says why it suggests a gift.

#### Scenario: Most wanted
- **WHEN** Anna would like two games as much, and the owner wants one of them most of all
- **THEN** that one comes first

#### Scenario: Taste of the friend
- **WHEN** Anna loves Azul, and a wish looks like Azul
- **THEN** it comes before a wish that looks like a game she dislikes, and she reads that it looks like Azul

#### Scenario: Expansion of a favourite
- **WHEN** Anna loves Wingspan, and the owner wants an expansion for it
- **THEN** she reads that she loves Wingspan

## REMOVED Requirements

### Requirement: Suggest what they would play together
**Reason**: There are no own names for mechanics any more.
**Migration**: See "Suggest a fitting gift".
