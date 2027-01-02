# access-control Specification

## Purpose

Lets the owner and invited friends in with little effort, keeps everyone else out, and keeps owner-only information private.

## Requirements

### Requirement: Protect every page
The system SHALL let visitors open only the login and invite pages. Nothing they receive MUST contain collection information.

#### Scenario: Visitor opens another page
- **WHEN** a visitor opens any other address
- **THEN** they see that an invite is needed, a field to paste a link, and nothing about the collection

### Requirement: Owner login
The system SHALL let the owner sign in with a username and password, and keep them signed in on that device for 90 days after their last visit.

#### Scenario: Correct login
- **WHEN** the owner enters the right username and password
- **THEN** they arrive at the page they first tried to open

### Requirement: Limit login attempts
The system SHALL refuse login attempts from a visitor for 15 minutes after five wrong passwords from that visitor within 15 minutes. Other visitors and signed-in devices MUST NOT be affected.

#### Scenario: Attacker guesses
- **WHEN** one visitor enters five wrong passwords
- **THEN** that visitor is refused for 15 minutes, while the owner can still sign in elsewhere

### Requirement: Owner is a person too
The system SHALL treat the owner as a person with a display name, who can rate and be chosen as a player, and MUST NOT allow the owner to be removed.

#### Scenario: Owner in the people list
- **WHEN** the owner opens the people page
- **THEN** they see themselves without an option to remove

### Requirement: Personal invite links
The system SHALL let the owner create a personal link for each friend that signs them in without a password. The link MUST be impossible to guess.

#### Scenario: First use
- **WHEN** a friend opens their link and confirms
- **THEN** they are recognised by name and signed in

#### Scenario: Another device
- **WHEN** the friend opens the same link on another phone and confirms
- **THEN** they are signed in there too, as the same person

### Requirement: Confirm before signing in
The system SHALL NOT sign anyone in until they confirm on the page their link opens. Until then, the link MUST stay usable in another browser.

#### Scenario: Link opened inside a chat app
- **WHEN** a friend opens the link inside a chat app and then opens that page in their normal browser
- **THEN** they can still confirm and sign in there

#### Scenario: Link preview
- **WHEN** a chat app fetches the link to show a preview
- **THEN** nobody is signed in and the preview does not show the friend's name

### Requirement: Warn when already signed in
The system SHALL name both people and change nothing until confirmed when someone opens an invite link while signed in as another person.

#### Scenario: Owner checks a link
- **WHEN** the owner opens Anna's link and does not confirm
- **THEN** the owner stays signed in as the owner

### Requirement: Sign in by pasting a link
The system SHALL let visitors paste their personal link on the invite page, and then take them to the page they first tried to open.

#### Scenario: Other browser
- **WHEN** a friend opens an address in a browser that does not know them and pastes their link
- **THEN** they are signed in there and arrive at that address

### Requirement: Stay signed in
The system SHALL keep a friend signed in on a device for one year after their last visit, and each visit MUST renew that year.

#### Scenario: Return visit
- **WHEN** a friend visits in month 11 and again in month 20
- **THEN** they are still signed in

### Requirement: View an invite link again
The system SHALL let the owner view and copy the current link of any friend, and see when it was last used to sign in. Friends MUST never see any invite link.

#### Scenario: Friend lost the link
- **WHEN** the owner opens a friend on the people page
- **THEN** the link can be copied and sent again, and the friend stays signed in on other devices

### Requirement: Replace or remove access
The system SHALL let the owner replace a friend's link or remove their access. Both MUST sign that friend out everywhere at once.

#### Scenario: Replace a shared link
- **WHEN** the owner replaces a link
- **THEN** the old link and every device that used it stop working

#### Scenario: Give access again
- **WHEN** the owner removes a friend's access and later creates a new link for them
- **THEN** the friend returns as the same person

### Requirement: Manage people
The system SHALL let the owner add, rename and list people, with or without a link. Names MUST be unique.

#### Scenario: Player without access
- **WHEN** the owner adds a person without a link
- **THEN** the person is listed and cannot sign in

#### Scenario: Name already used
- **WHEN** the owner adds a second Anna
- **THEN** it is refused with a request for a different name

### Requirement: Keep owner-only information private
The system SHALL let only the owner change games, plays and people. Friends MUST never receive what the owner paid, sale plans, sell suggestions, "what to bring" or who played, except who won, how often who wins most played along, and plays they joined themselves. Of the want list they only receive ideas for a gift.

#### Scenario: Friend tries an owner page
- **WHEN** a friend opens the address of an owner-only page
- **THEN** access is refused

### Requirement: End every sign-in of the owner
The system SHALL let the owner sign out on all their own devices at once, including the one in hand. The same happens by itself when the owner gets a new password. Friends stay signed in.

#### Scenario: Lost phone
- **WHEN** the owner lost a phone and signs out everywhere on a laptop
- **THEN** the phone and the laptop are signed out, and Anna is still signed in

#### Scenario: New password
- **WHEN** the owner sets a new password and the app starts again
- **THEN** every device of the owner has to sign in with the new one

### Requirement: Invite by QR code
The system SHALL let the owner show the current link of a friend as a QR code. The code appears only when the owner asks for it, and stops working together with the link.

#### Scenario: Friend next to the owner
- **WHEN** Anna scans the code from the phone of the owner and confirms that she is Anna
- **THEN** she is signed in on her own phone, without a message from the owner

#### Scenario: Code of a replaced link
- **WHEN** the owner replaces the link of Anna
- **THEN** the old code stops working, and the page shows a new one

### Requirement: Remove a friend completely
The system SHALL let the owner remove a friend with their access, scores, comments, votes, answers and everything else they said, after a confirmation. Plays stay without that friend. It MUST NOT remove somebody who still has a game of the owner.

#### Scenario: Gone completely
- **WHEN** the owner removes Anna completely
- **THEN** she is signed out and in no list any more, and the plays and ratings of others stay

#### Scenario: Played without the owner
- **WHEN** Anna and Bram played Root without the owner, and the owner removes both
- **THEN** that play still counts for Root, and not as a play of the owner

#### Scenario: Still has a game
- **WHEN** the owner removes Anna while she has Azul at home
- **THEN** she is not removed, and the page says that she still has a game
