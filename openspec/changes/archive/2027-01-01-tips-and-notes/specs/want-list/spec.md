## MODIFIED Requirements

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
