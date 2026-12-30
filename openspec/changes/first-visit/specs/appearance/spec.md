# Spec Delta

## Purpose

Lets everyone use the app in a light or a dark look that suits them.

## ADDED Requirements

### Requirement: Follow the device
The system SHALL use the light or dark look that the device prefers, until someone chooses one.

#### Scenario: Dark phone
- **WHEN** a friend whose phone uses a dark look opens the app
- **THEN** the app is dark

### Requirement: Choose a look
The system SHALL let everyone choose light, dark or the device's own look on every page, and MUST remember that choice on that device.

#### Scenario: Dark by choice
- **WHEN** someone on a light laptop chooses dark on a game page
- **THEN** that page and all others are dark on that laptop, also on the next visit
