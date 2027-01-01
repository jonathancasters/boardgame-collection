# tips Specification

## Purpose

Lets friends point the owner to games that are not on the shelf.

## ADDED Requirements

### Requirement: Give a tip
The system SHALL let a friend name a game that the owner should look at, and say why if they like. Only the owner and that friend see it.

#### Scenario: Good idea
- **WHEN** Anna gives the tip Heat, because "you love racing"
- **THEN** the owner sees on the shelf that Anna has a tip, and finds it with her reason above the want list

#### Scenario: Other friends
- **WHEN** Bram opens the page for tips
- **THEN** he does not see the tip of Anna

#### Scenario: On the shelf already
- **WHEN** Anna gives a tip for a game that is on the shelf
- **THEN** it is refused with that explanation, and what she typed stays

#### Scenario: On the want list already
- **WHEN** Anna gives a tip for a game that is on the want list
- **THEN** the tip is accepted without telling her, and the owner sees that the game was on the list already

### Requirement: Decide about a tip
The system SHALL let the owner put a tip with the games to look into, or say no. The friend MUST NOT see which.

#### Scenario: Look into it
- **WHEN** the owner takes the tip of Anna along
- **THEN** the game stands with the games to look into, with her name and reason

#### Scenario: Say no
- **WHEN** the owner says no to a tip
- **THEN** it is gone from his page, and nothing changes for Anna

#### Scenario: Bought in the meantime
- **WHEN** the game of an open tip has come on the shelf since then
- **THEN** the owner sees that, and can only put the tip away

### Requirement: Take a tip back
The system SHALL let a friend take back their own tip.

#### Scenario: Take it back
- **WHEN** Anna takes back a tip that the owner took along before
- **THEN** the game stays with the games to look into, without her name and reason
