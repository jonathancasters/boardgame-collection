## MODIFIED Requirements

### Requirement: Profile menu
The system SHALL open a menu when someone taps their own picture, on every page and without leaving it. The menu shows their full name and lets them sign out on that device. For the owner it also leads to the people, the labels, and the QR codes.

#### Scenario: Owner opens the menu
- **WHEN** the owner taps their portrait on a game page
- **THEN** the menu opens on that page, with the ways to manage the app

#### Scenario: Friend opens the menu
- **WHEN** a friend taps their picture
- **THEN** the menu holds nothing that only the owner may do

#### Scenario: Sign out
- **WHEN** a friend signs out in the menu
- **THEN** that device no longer shows the collection
