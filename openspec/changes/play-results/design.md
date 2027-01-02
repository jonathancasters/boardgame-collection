# Design

## Data

- `play_players` gets `place` and `points`, both empty when unknown. First place is a win. So a winner is always a player, and leaves with the player
- `plays.outcome`: nothing, `COMPETED`, `WON_TOGETHER` or `LOST_TOGETHER`, and `plays.shared_points` for a score of everyone together. `COMPETED` without a first place means that somebody outside the app won
- `games.lowest_wins`: whether the lowest score is the best one

## A page of its own

The form for a play is long already, and only after saving the app knows who played. So saving leads to `/plays/{id}/result`, with a row per player: a crown to tap, and behind "places and scores" two small fields. It works without JavaScript. "Skip" is a link to where the owner went before.

## Statistics count honestly

Only plays with a result count. A percentage shows from five plays on, because winning the only play says nothing.
