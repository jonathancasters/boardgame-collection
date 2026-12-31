# Spec Delta

## ADDED Requirements

### Requirement: Leave out what is lent
The system SHALL not suggest a game that is lent out, but list it with who has it. When that person is at the table, the game can be suggested, with the reminder to bring it.

#### Scenario: Somebody else has it
- **WHEN** Bram has Azul, and the owner plays with Anna
- **THEN** Azul is not suggested, and the page says that Bram has it

#### Scenario: The borrower comes along
- **WHEN** Bram has Azul, and the owner plays with Bram
- **THEN** Azul can be suggested, and the page says to ask Bram to bring it
