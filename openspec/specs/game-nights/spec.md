# game-nights Specification

## Purpose

Plan an evening with friends: who comes, what they want to play most, and until when it takes.

## Requirements

### Requirement: Plan a game night
The system SHALL let the owner plan a game night with a day that is not over and at least one invited friend. A time, a place and a note are optional. The owner can change and cancel it. When the day changes, everybody is asked again if they come.

#### Scenario: Friday at my place
- **WHEN** the owner plans Friday at 20:00 and invites Anna and Bram
- **THEN** all three see it on top of the shelf and in their list of game nights, and Cato does not

#### Scenario: Forgot something
- **WHEN** the owner chooses yesterday, or invites nobody
- **THEN** the app says what is wrong, and keeps the rest that was filled in

#### Scenario: Another day
- **WHEN** Anna said yes, and the owner moves the evening to Saturday
- **THEN** Anna is asked again

#### Scenario: Cancelled
- **WHEN** the owner cancels it
- **THEN** nobody sees it any more

### Requirement: Say if you come
The system SHALL let invited friends answer yes, maybe or no, and change that until the day is over. Everyone who is invited sees who else is invited and what they answered. A friend who is not invited cannot open the evening.

#### Scenario: Anna comes
- **WHEN** Anna answers yes
- **THEN** the owner and Bram see that she comes

#### Scenario: Not invited
- **WHEN** Cato opens the link that somebody passed on
- **THEN** he sees nothing of the evening

#### Scenario: Too late
- **WHEN** the day is over
- **THEN** answers and votes can no longer change

### Requirement: Propose games
The system SHALL let the owner put up to eight base games from the shelf on the list, and take them off. It offers games that suit the owner and everyone who did not say no, as the suggestions would on that day.

#### Scenario: Four people come
- **WHEN** three invited friends did not say no
- **THEN** the games that the app offers suit four players

#### Scenario: Rested by then
- **WHEN** a game is played too recently for tonight, but not for the evening itself
- **THEN** the app can offer it

#### Scenario: Sold in the meantime
- **WHEN** a game on the list is sold
- **THEN** it is no longer shown there

### Requirement: Vote for games
The system SHALL let everyone who is invited, and the owner, vote in advance for the games on the list that they want to play most, also before they say if they come. Friends see how many votes a game has, and only the owner sees whose. Votes of someone who does not come do not count.

#### Scenario: Two votes for Root
- **WHEN** Anna and Bram vote for Root, and Anna for Azul too
- **THEN** Root comes first with two votes, and Bram does not see who voted

#### Scenario: Not coming after all
- **WHEN** Anna voted for Azul and then answers no
- **THEN** her vote does not count

### Requirement: Rank the list
The system SHALL put the game with the most votes first. With as many votes, the game that everyone together rated higher comes first. Among games that nobody voted for, the newest on the list comes first.

#### Scenario: As many votes
- **WHEN** Azul and Root have one vote each, and Azul is rated higher
- **THEN** Azul comes first

#### Scenario: New on the list
- **WHEN** the owner adds Coup
- **THEN** it comes above the other games without votes, and below the games with votes

### Requirement: Decide what is played
The system SHALL let the owner choose games from the list, whatever the votes are. Everyone who is invited sees which ones.

#### Scenario: What we really play
- **WHEN** Root has the most votes, and the owner chooses Azul
- **THEN** everyone sees that Azul is played

### Requirement: Estimate how long it takes
The system SHALL estimate how long the chosen games take together, from their shortest to their longest playtime, with fifteen minutes per game to set up and explain. When the evening has a time, and the games take less than a day, it also says until when. While nothing is chosen, it does this for the whole list. Games without a playtime are named, because they are not counted.

#### Scenario: Until when
- **WHEN** the evening starts at 20:00, and the chosen game takes 30 to 45 minutes
- **THEN** the page says that it takes 45 minutes to an hour, until between 20:45 and 21:00

### Requirement: Play what was chosen
The system SHALL let the owner log a play from the list, from the day itself, with that day and everyone who said yes already filled in.

#### Scenario: On the table
- **WHEN** Anna said yes, Bram said no, and the owner picks Root from the list the day after
- **THEN** the play has the day of the evening, with the owner and Anna

### Requirement: Tell the group
The system SHALL let the owner share a game night through the apps on their phone, with a message that says when it is and a link to answer. Where a device cannot share, the owner copies the link.

#### Scenario: Tell the group
- **WHEN** the owner shares the game night of Friday 15 January at 20:00
- **THEN** the message has that day and hour, asks who is coming, and ends with the link

### Requirement: Bring your own game
The system SHALL let a friend who is invited and did not say no put up to three games of their own on the list, and take them off again. Everyone who is invited sees who brings it, and votes for it like for any other game. These games do not count for the eight games of the owner. They are not shown while that friend does not come. Outside the game night, friends never see such a game.

#### Scenario: Bram brings Heat
- **WHEN** Bram brings Heat, and Anna votes for it
- **THEN** Heat comes first, and everyone who is invited sees that Bram brings it

#### Scenario: Stays at home
- **WHEN** Bram says that he does not come after all
- **THEN** Heat is no longer on the list

#### Scenario: Jonathan has it already
- **WHEN** Anna wants to bring Azul, and it stands on the shelf
- **THEN** the app says so, and suggests to ask the owner to put it on the list

#### Scenario: What Jonathan thinks of it
- **WHEN** the owner played Heat somewhere else and gave it a 3, and Bram brings Heat
- **THEN** the guests see neither the score nor the plays

#### Scenario: One is enough
- **WHEN** Bram brings Heat, and Anna wants to bring it too
- **THEN** the app says that somebody else brings it

#### Scenario: Played his game
- **WHEN** the owner logs a play of Heat from the list
- **THEN** the name, the day and who came are filled in, and the play goes to the journal

### Requirement: Pick the game that you bring
The system SHALL suggest games from BoardGameGeek while a guest types the name of a game to bring. What the guest picks is linked, and shows its players, playtime and complexity on the list. Who picks nothing brings the game with the name as typed. Without an answer from BoardGameGeek, bringing a game works all the same.

#### Scenario: Which Heat
- **WHEN** Bram types "heat" and picks Heat: Pedal to the Metal
- **THEN** that game is on the list with its playtime, and the evening is longer

#### Scenario: Not on BoardGameGeek
- **WHEN** Bram types "Grandma's goose game" and picks nothing
- **THEN** it is on the list with that name

#### Scenario: BoardGameGeek is away
- **WHEN** BoardGameGeek does not answer, and Bram brings "Heat"
- **THEN** it is on the list with that name

### Requirement: Show covers on the list
The system SHALL show a small cover with each game on the list of a game night that has one, also with a linked game that a guest brings. Only who is invited can see the cover of a game that a guest brings.

#### Scenario: Recognise the box
- **WHEN** Azul is on the list and Bram brings a linked Heat
- **THEN** Anna sees both covers, and somebody who is not invited cannot open that of Heat

### Requirement: Show how the group did before
The system SHALL show with each game from the shelf on the list who won it last and who won it most often, of the owner and everyone who did not say no. A play counts when at least two of them played it. Who won most often follows the same rules as on the page of the game. A game that is played together shows how often this group beat it. Nothing is shown when the group has no result for that game, or for a game that a guest brings.

#### Scenario: Revenge
- **WHEN** the owner, Anna and Bram come, Bram won Azul twice against Anna, and Anna won it last
- **THEN** Azul says that, of you, Anna won last and Bram won most often

#### Scenario: Other people
- **WHEN** Cato won Azul last week against Daan, and neither of them comes
- **THEN** that does not count

#### Scenario: Winner who is not there
- **WHEN** Cato won Azul last against Anna and Bram, and only Anna and Bram come
- **THEN** Azul names who of Anna and Bram won last

#### Scenario: Stays at home
- **WHEN** Bram says that he does not come
- **THEN** his wins are not in the history any more

### Requirement: Never tell who lost
The system SHALL show friends only the history of plays they joined when at most three people come, because with so few it would tell who lost.

#### Scenario: Three people
- **WHEN** the owner won Azul from Anna, and only Anna and Bram come
- **THEN** Anna sees that, and Bram does not

### Requirement: Look back on the evening
The system SHALL show on the page of a game night, from that day on, which games were played and who won them. A play belongs to the evening when it has the same day and at least two people who did not say no. A game that is not on the shelf or the list of that evening is only shown to who played it. Places, scores and who did not win are only for who was at that table, and for the owner.

#### Scenario: The morning after
- **WHEN** Anna won Heat and Bram won Azul on Friday
- **THEN** everyone who was invited sees both on the page of that evening

### Requirement: See your game nights at a glance
The system SHALL show with each game night in the overview when and where it is, the picture of everyone who did not say no, and how many games are chosen. Who may come, and who did not answer yet, can be told apart from who comes. While nothing is chosen, it says how many games are on the list. The owner sees the same for earlier game nights.

#### Scenario: Friday in one look
- **WHEN** Bram comes, Anna says maybe, Cato says no, and the owner chose two of the three games on the list
- **THEN** the overview shows the place, the pictures of the owner, Bram and Anna, and that two games are chosen

#### Scenario: Nothing chosen yet
- **WHEN** three games are on the list and none is chosen
- **THEN** the overview says that three games are on the list
