# appearance Specification

## Purpose

Lets everyone use the app in a light or a dark look that suits them.

## Requirements

### Requirement: Follow the device
The system SHALL use the light or dark look that the device prefers, until someone switches.

#### Scenario: Dark phone
- **WHEN** a friend whose phone uses a dark look opens the app
- **THEN** the app is dark

### Requirement: Switch between light and dark
The system SHALL let everyone switch between light and dark on every page with one button, a moon while it is light and a sun while it is dark. It MUST remember the choice on that device.

#### Scenario: Dark by choice
- **WHEN** someone on a light laptop taps the moon on a game page
- **THEN** that page and all others are dark on that laptop, also on the next visit, and the button shows a sun
