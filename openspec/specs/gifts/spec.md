# gifts Specification

## Purpose

Helps friends to choose a gift that the owner wants and that they can play together, without spoiling the surprise.

## Requirements

### Requirement: Suggest a gift
The system SHALL suggest at most five gifts from the want list to a friend. Only what is for sale and still to buy can be a gift, so never a campaign, something on its way or something the owner is still looking into. The note of the owner MUST NOT be shown.

#### Scenario: For sale
- **WHEN** Heat is to buy, and Anna looks for a gift
- **THEN** she sees Heat, with its price and a link to compare prices

#### Scenario: Cannot be wrapped
- **WHEN** the rest of the list is a campaign, an ordered game and a game to look into
- **THEN** Anna does not see those

### Requirement: Stay within the budget
The system SHALL only suggest gifts that cost no more than the budget, when the friend gives one. It says how many gifts were left out because their price is not known.

#### Scenario: Budget
- **WHEN** Anna wants to spend 40 euro, and Heat costs 40 and Root 41
- **THEN** she sees Heat and not Root

#### Scenario: Unknown price
- **WHEN** nobody knows what Ark Nova costs, and Anna gives a budget
- **THEN** she does not see it, but reads that there is one more without a price

### Requirement: Suggest what they would play together
The system SHALL put first what the owner wants most of all and what the friend would like to play, judged by the friend’s own ratings. An expansion counts as the game that it belongs to. It says why it suggests a gift.

#### Scenario: Most wanted
- **WHEN** Anna would like two games as much, and the owner wants one of them most of all
- **THEN** that one comes first

#### Scenario: Taste of the friend
- **WHEN** Anna loves Azul, and a wish looks like Azul
- **THEN** it comes before a wish that looks like a game she dislikes, and she reads that it looks like Azul

#### Scenario: Own name for a mechanic
- **WHEN** the owner calls tile placement "Puzzling", and Anna loves Azul, which has it
- **THEN** a wish with tile placement on BoardGameGeek still looks like Azul

#### Scenario: Expansion of a favourite
- **WHEN** Anna loves Wingspan, and the owner wants an expansion for it
- **THEN** she reads that she loves Wingspan

### Requirement: Keep the surprise
The system SHALL let a friend say what they are going to give. Other friends do not get that idea any more, and the owner MUST NOT learn about it. The friend can change their mind, and can see when the owner has it by now. Who cannot sign in any more gives nothing either.

#### Scenario: Chosen
- **WHEN** Anna chooses Heat
- **THEN** Bram does not see Heat any more, and the owner sees no difference

#### Scenario: Same moment
- **WHEN** Bram chooses Heat just after Anna did
- **THEN** he reads that it has gone

#### Scenario: Change of mind
- **WHEN** Anna does not want to give Heat after all
- **THEN** Bram can choose it

#### Scenario: Bought it himself
- **WHEN** Anna is giving Heat, and the owner orders it or takes it off the list
- **THEN** Anna reads that he does not need it any more
