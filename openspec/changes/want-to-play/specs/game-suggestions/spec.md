# Spec Delta

## ADDED Requirements

### Requirement: Prefer what somebody asked for
The system SHALL suggest a game sooner when people at the table marked it as one they want to play, and name them. For them it does not rest, even if they played it recently, and their own low score does not keep it away.

#### Scenario: Asked for
- **WHEN** Anna is a bit fonder of Azul than of Root, but wants to play Root
- **THEN** Root is suggested first, and the reason is that Anna wants to play it

#### Scenario: Not with other people
- **WHEN** Cato wants to play Root, and Cato is not at the table
- **THEN** that does not change the suggestions

#### Scenario: Again already
- **WHEN** Anna and Bram played Root yesterday, and Anna wants to play it again
- **THEN** Root can be suggested to them
