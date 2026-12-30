# Design

## Context

A game and owning it were already stored apart. Everything that friends see starts from the games on the shelf.

## Decisions

- **A game of someone else is a game without a place in the collection.** When it is bought, the same game gets that place, so plays and score come along by themselves.
- **The shelf keeps asking only for games in the collection.** Games of others have their own small class and queries, so no page for friends can show them by mistake.
- **The same name or BGG number means the same game.** It makes the want list, the journal and the shelf fit together without links that the owner has to make.
- **The place belongs to the play.** Friends meet at different tables with the same game.
- **The score is the ordinary rating of the owner.** It becomes visible to friends only when the game is on the shelf, like every other rating of the owner.
- **One plus button instead of a button on each page.** On a phone it is in the middle of the bar at the bottom, where a thumb can reach it.
