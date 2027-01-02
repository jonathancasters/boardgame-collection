# notifications Specification

## Purpose

Tells people what they want to know on their phone, without opening the app.

## Requirements

### Requirement: Turn on notifications
The system SHALL let the owner and friends turn on notifications on the device they use, and turn them off again. Without that, a device gets none. Where a browser cannot show them, the app says so, and explains on an iPhone that the app has to be on the home screen first.

#### Scenario: Only on her phone
- **WHEN** Anna turns on notifications on her phone, and not on her laptop
- **THEN** only her phone gets them

#### Scenario: Signed out
- **WHEN** Anna signs out on her phone, or the owner removes her access
- **THEN** that phone gets no more notifications

#### Scenario: Does it work
- **WHEN** Anna asks for a test
- **THEN** a few seconds later her phone shows a notification, and no other device does

### Requirement: Choose what you hear about
The system SHALL let a friend choose between game nights, new games, or both, on each device. Who chooses neither turns them off.

#### Scenario: No new games
- **WHEN** Anna only wants to hear about game nights, and a game joins the shelf
- **THEN** she hears nothing

### Requirement: Hear about a game night
The system SHALL tell a friend when they are invited to a game night, and when it is moved to another day. Who did not say no also hears when the time or the place changes, and when it is cancelled. A notification is in the language of the friend, and opens that game night. Nobody hears about an evening that is over, also not when their phone was off until then. Who is taken off the list hears nothing.

#### Scenario: Invited
- **WHEN** the owner plans Friday at 20:00 and invites Anna
- **THEN** her phone shows that the owner invites her for that Friday at 20:00, and Bram hears nothing

#### Scenario: Invited later
- **WHEN** the owner invites Bram too, and changes nothing else
- **THEN** Bram hears that he is invited, and Anna hears nothing

#### Scenario: Another day for everyone
- **WHEN** the owner moves the evening to Saturday
- **THEN** Anna, and Bram who said no, hear the new day and are asked if they come

#### Scenario: An hour earlier
- **WHEN** the owner changes the time, and Bram said no
- **THEN** Anna hears the new time, and Bram hears nothing

#### Scenario: It is off
- **WHEN** the owner cancels the evening
- **THEN** everyone who did not say no hears that

### Requirement: Hear about new games
The system SHALL tell friends at the end of the day which games joined the shelf, in one notification. Games that were there when a friend last opened the app are left out, and so are expansions.

#### Scenario: Three new games
- **WHEN** the owner adds three games on one day
- **THEN** Anna gets one notification that names them

#### Scenario: Saw it already
- **WHEN** Anna opened the app after the owner added Azul
- **THEN** she hears nothing about Azul

### Requirement: Hear who answers
The system SHALL tell the owner when a friend answers an invitation with something else than before. It waits a moment, so that who changes their mind at once is heard once.

#### Scenario: Anna says yes
- **WHEN** Anna answers yes, and then taps yes again
- **THEN** the owner hears once that she comes, and for which day

#### Scenario: Wrong button
- **WHEN** Anna taps no, and yes right after
- **THEN** the owner only hears that she comes

### Requirement: Try it with a few friends
The system SHALL only offer notifications to the owner, and to the friends who the owner lets try them. When the owner changes his mind, the devices of that friend get no more notifications.

#### Scenario: Anna may try
- **WHEN** the owner lets Anna try notifications, and not Bram
- **THEN** Anna finds them in the menu, and Bram does not
