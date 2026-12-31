# Spec Delta

## ADDED Requirements

### Requirement: Invite by QR code
The system SHALL let the owner show the current link of a friend as a QR code. The code appears only when the owner asks for it, and stops working together with the link.

#### Scenario: Friend next to the owner
- **WHEN** Anna scans the code from the phone of the owner and confirms that she is Anna
- **THEN** she is signed in on her own phone, without a message from the owner

#### Scenario: Code of a replaced link
- **WHEN** the owner replaces the link of Anna
- **THEN** the old code stops working, and the page shows a new one
