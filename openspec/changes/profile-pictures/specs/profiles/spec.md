# Spec Delta

## Purpose

Makes people easy to recognise in the app without asking them for a photo.

## ADDED Requirements

### Requirement: Show initials
The system SHALL show the first letters of a friend's first name and surname in a colour as their picture. The owner has a portrait of their own.

#### Scenario: First name and surname
- **WHEN** the owner adds Jan De Smet
- **THEN** his picture shows JD

#### Scenario: Only a first name
- **WHEN** the owner adds Anna
- **THEN** her picture shows A

### Requirement: Own page
The system SHALL give everyone a page with their own name and picture, from which they sign out on that device.

#### Scenario: Sign out
- **WHEN** a friend signs out on their own page
- **THEN** that device no longer shows the collection

### Requirement: Show who said what
The system SHALL show pictures next to names with ratings, on the taste map and where the owner chooses players. The name MUST always be there too.

#### Scenario: Ratings of a game
- **WHEN** a friend opens a game that Anna rated
- **THEN** Anna's rating stands there with her name and her picture
