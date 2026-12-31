# Spec Delta

## ADDED Requirements

### Requirement: End every sign-in of the owner
The system SHALL let the owner sign out on all their own devices at once, including the one in hand. The same happens by itself when the owner gets a new password. Friends stay signed in.

#### Scenario: Lost phone
- **WHEN** the owner lost a phone and signs out everywhere on a laptop
- **THEN** the phone and the laptop are signed out, and Anna is still signed in

#### Scenario: New password
- **WHEN** the owner sets a new password and the app starts again
- **THEN** every device of the owner has to sign in with the new one
