# visits Specification

## Purpose

Lets the owner see whether friends use the app, without following them.

## ADDED Requirements

### Requirement: Count days
The system SHALL count on how many days of each month a person came by, and keep that for 12 months. It MUST NOT keep which pages they opened, at what times, or from where.

#### Scenario: Twice on one day
- **WHEN** Anna opens the app in the morning and in the evening
- **THEN** that counts as one day

#### Scenario: Long ago
- **WHEN** a month is more than 12 months old
- **THEN** its days are gone

### Requirement: Show who comes by
The system SHALL show the owner on how many days each friend came by, who was invited but did not come, and how many friends came by this month. His own days stand apart. Friends MUST NOT see any of this.

#### Scenario: Friend or only me
- **WHEN** Anna came by on 2 days, the owner on 5, and Bram never used his link
- **THEN** the owner reads 2 for Anna and 5 for himself, and that Bram did not come

#### Scenario: Friend looks
- **WHEN** Anna opens the statistics
- **THEN** she sees nothing about visits
