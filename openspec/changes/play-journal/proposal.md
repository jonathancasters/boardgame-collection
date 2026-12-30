# Proposal

## Why

The owner also plays games that friends or a board game café own. Those plays are lost today, although they show what he played this year and which games he might want himself.

## What Changes

- Log a play of a game that is not on the shelf
- Add a page of its own, the play journal, with everything the owner played in a year: his own games and those of others
- Move a game from the journal to the want list or the shelf, with its plays
- Out of scope for now: ratings for games that are not on the shelf, and showing the journal to friends

## Capabilities

### New Capabilities
- `play-journal`: what the owner played in a year, also when the game belongs to someone else

### Modified Capabilities

None. The shelf, its totals and its statistics keep counting only the collection.

## Impact

- Adds one page to the owner's menu
- Games exist that are not part of the collection

## Open Questions

To answer by the owner before this is built:

1. Does the journal hold only plays that the owner joined, or also plays of his own games without him? The spec now says: the plays he joined, and those logged without players.
2. May friends see the journal, or a part of it? The spec now says: no.
3. Should the owner be able to give a score to a game he does not own? It could help to decide whether to buy it. The spec now leaves this out.
4. Plays before 1 January 2027 are refused for the collection. Is that fine for the journal too? The spec now says: yes.
