# Proposal

## Why

Most games take longer with more people, so BoardGameGeek gives them a range, like 30 to 60 minutes. The app only takes one number, which makes the owner choose.

## What Changes

- Give a game a shortest and a longest playtime. One number is still enough
- Show the range wherever the playtime is shown
- Suggestions for a short evening look at the longest playtime
- Games that already have a playtime keep it
- Out of scope: estimating how long a game takes with a certain number of players

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `game-collection`: a playtime can be a range
- `game-suggestions`: which playtime counts when the owner gives a time

## Impact

- The form for a game gets a second field for the playtime
