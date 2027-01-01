# want-list Specification

## Purpose

Keeps track of the games and expansions that the owner wants or has ordered, and of where to get them.

## Requirements

### Requirement: Keep a want list
The system SHALL let the owner add, change and remove wanted games. A name is enough. A BGG number, a base game from the shelf that it expands, a note and an expected date are optional.

#### Scenario: Only a name
- **WHEN** the owner adds a wish with only a name
- **THEN** it appears on the want list

#### Scenario: Wanted expansion
- **WHEN** the owner adds an expansion for a game on the shelf
- **THEN** the list shows which game it belongs to

### Requirement: Add a wish quickly
The system SHALL first ask what it is: a game that is for sale, a campaign on Gamefound or Kickstarter, or a note about a game to look into. It then asks only for what that kind needs: a name or an address on BoardGameGeek, the address of the campaign, or a name and what the owner knows about it. Everything else can be added later.

#### Scenario: Game that is for sale
- **WHEN** the owner chooses a game that is for sale, types Heat and saves
- **THEN** Heat is on the list with a link to compare prices

#### Scenario: Address on BoardGameGeek
- **WHEN** the owner pastes the address of Heat on BoardGameGeek instead of a name
- **THEN** Heat is on the list, linked to that page

#### Scenario: Campaign
- **WHEN** the owner chooses a campaign and pastes its address
- **THEN** it is on the list with a link to that campaign

#### Scenario: Quick note
- **WHEN** the owner chooses a note, types Heat and "racing with cards", and saves
- **THEN** Heat stands with the games to look into, with that note

### Requirement: Keep it apart from the collection
The system SHALL keep wishes out of the shelf, its totals and the statistics, and MUST NOT show them to friends, except as ideas for a gift.

#### Scenario: Friend looks around
- **WHEN** a friend opens the shelf or the address of the want list
- **THEN** they learn nothing about what the owner wants

### Requirement: Know how sure a wish is
The system SHALL keep each wish in one of three states: to look into, when the owner is not sure that it fits the collection, to buy, and on its way. The list shows these apart, and each wish offers its next step without opening a form.

#### Scenario: Not sure yet
- **WHEN** the owner adds a game to look into
- **THEN** it stands apart from the games to buy

#### Scenario: Convinced
- **WHEN** the owner decides to get a game that they were looking into
- **THEN** it moves to the games to buy with one tap, with its note and links

#### Scenario: Not for me
- **WHEN** the owner decides against a game that they were looking into, and confirms
- **THEN** it leaves the list

#### Scenario: Ordered
- **WHEN** the owner says that a game to buy is ordered or backed
- **THEN** it moves to the games that are on their way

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
- **WHEN** two games to buy have running campaigns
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

### Requirement: Follow a Kickstarter campaign
The system SHALL let the owner add the address of a Kickstarter campaign, and take the name from that address. Kickstarter does not share the rest, so the owner can add the end date.

#### Scenario: Paste a Kickstarter address
- **WHEN** the owner adds only the address of a Kickstarter campaign
- **THEN** it is on the list under the name in that address, with a link, and asks for the end date

#### Scenario: End date by hand
- **WHEN** the owner fills in when that campaign ends
- **THEN** the list counts the days, and sorts it between the other running campaigns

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

### Requirement: Help who gives a gift
The system SHALL let the owner mark what they want most of all, and say about what a wish costs.

#### Scenario: Most wanted
- **WHEN** the owner marks Heat with one tap
- **THEN** it is marked until they tap it again

#### Scenario: Price
- **WHEN** the owner says that Heat costs € 44,95
- **THEN** the list shows about € 45
