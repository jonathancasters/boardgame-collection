# profiles Specification

## Purpose

Makes people easy to recognise in the app without asking them for a photo.

## Requirements

### Requirement: Show initials
The system SHALL show the first letters of a friend's first name and surname in a colour as their picture. The owner has a portrait of their own.

#### Scenario: First name and surname
- **WHEN** the owner adds Jan De Smet
- **THEN** his picture shows JD

#### Scenario: Only a first name
- **WHEN** the owner adds Anna
- **THEN** her picture shows A

### Requirement: Profile menu
The system SHALL open a menu when someone taps their own picture, on every page and without leaving it. The menu shows their full name and lets them sign out on that device. For the owner it also leads to the people, the mechanics and tags, and the QR codes.

#### Scenario: Owner opens the menu
- **WHEN** the owner taps their portrait on a game page
- **THEN** the menu opens on that page, with the ways to manage the app

#### Scenario: Friend opens the menu
- **WHEN** a friend taps their picture
- **THEN** the menu holds nothing that only the owner may do

#### Scenario: Sign out
- **WHEN** a friend signs out in the menu
- **THEN** that device no longer shows the collection

### Requirement: Show who said what
The system SHALL show pictures next to names with ratings, on the taste map and where the owner chooses players. The name MUST always be there too.

#### Scenario: Ratings of a game
- **WHEN** a friend opens a game that Anna rated
- **THEN** Anna's rating stands there with her name and her picture
