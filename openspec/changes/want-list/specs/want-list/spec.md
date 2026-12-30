# Spec Delta

## Purpose

Keeps track of the games and expansions that the owner wants or has ordered, and of where to get them.

## ADDED Requirements

### Requirement: Keep a want list
The system SHALL let the owner add, change and remove wanted games. A name is enough. A BGG number, a base game from the shelf that it expands, a note and an expected date are optional.

#### Scenario: Only a name
- **WHEN** the owner adds a wish with only a name
- **THEN** it appears on the want list

#### Scenario: Wanted expansion
- **WHEN** the owner adds an expansion for a game on the shelf
- **THEN** the list shows which game it belongs to

### Requirement: Keep it apart from the collection
The system SHALL keep wishes out of the shelf, its totals and the statistics, and MUST NOT show them to friends.

#### Scenario: Friend looks around
- **WHEN** a friend opens the shelf or the address of the want list
- **THEN** they learn nothing about what the owner wants

### Requirement: Separate wanted from on its way
The system SHALL let the owner mark a wish as ordered or backed, and show those apart from games that still have to be found.

#### Scenario: Backed campaign
- **WHEN** the owner marks a wish as on its way and expects it in spring 2027
- **THEN** it is listed under "on its way" with that date

### Requirement: Link to BGG
The system SHALL link a wish with a BGG number to its page on BoardGameGeek, and a wish without one to a search for its name there.

#### Scenario: Not on BGG yet
- **WHEN** a wish has no BGG number
- **THEN** its link searches BoardGameGeek for the name

### Requirement: Show where to buy it
The system SHALL let the owner keep links to shops with a wish, and offer a search on a price comparison site for each wish that is not on its way.

#### Scenario: Own shops
- **WHEN** the owner saves two shop addresses with a wish
- **THEN** the list shows a link to each, named after the shop's site

#### Scenario: Not an address
- **WHEN** the owner types something that is not a web address
- **THEN** the wish is not saved, the form explains why, and the other values are kept

### Requirement: Follow a Gamefound campaign
The system SHALL let the owner paste the address of a Gamefound campaign, and show its picture, its maker and when it ends or ended. Without a name, the wish takes the name of the campaign.

#### Scenario: Paste an address
- **WHEN** the owner adds a wish with only the address of a running campaign
- **THEN** it appears with the name, picture and end date of the campaign, and a link to it

#### Scenario: Ending soon
- **WHEN** two wanted games have running campaigns
- **THEN** the one that ends first is listed first

#### Scenario: Campaign ended
- **WHEN** a campaign has ended
- **THEN** the list says so, and keeps the link

#### Scenario: Gamefound does not know it
- **WHEN** the owner adds only an address, and Gamefound gives no answer or the campaign has not started
- **THEN** the wish is saved with its link, under the name in the address, and the list says that there are no details yet

#### Scenario: Gamefound is away later
- **WHEN** Gamefound cannot be reached after a campaign was shown before
- **THEN** the list still shows what was known

### Requirement: Move an arrived game to the shelf
The system SHALL let the owner add a wish to the collection with what is already known filled in. The wish leaves the list once the game is saved.

#### Scenario: It is here
- **WHEN** the owner says that a wanted game has arrived, chooses a main mechanic and saves
- **THEN** the game stands on the shelf and is gone from the want list

#### Scenario: Expansion arrives
- **WHEN** a wanted expansion of a game on the shelf arrives
- **THEN** it is added to that game

#### Scenario: Changed their mind
- **WHEN** the owner opens that form and leaves without saving
- **THEN** the wish is still on the list
