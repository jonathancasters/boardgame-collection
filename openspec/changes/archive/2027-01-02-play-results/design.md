# Design

## Data

- `play_players` gets `finish` and `points`, both empty when unknown. Finish 1 is a win. It is not called `place`, because that is where a play was
- `finish_given` says that the owner gave that place himself. Other places followed from the scores, and follow them again after a correction
- `plays.others` is how many people played who are not in the app, and `plays.others_won` how many of those won. Without this, a ratio of wins would count tables too small, and that can never be repaired later. Who is removed from the app becomes one of the others
- `plays.outcome` is empty, `COMPETED`, `WON_TOGETHER`, `LOST_TOGETHER` or `SCORED_TOGETHER`, with `plays.shared_points` for a score of everyone together
- `games.lowest_wins` says whether the lowest score is the best one. Empty until the owner said it, because guessing makes the worst player the champion. When it changes, places that followed from scores change too

## A page of its own

The form for a play is long already, and only after saving the app knows who played. So saving leads to `/plays/{id}/result`, with a row per player: a crown to tap, and two small fields behind "places and scores". It works without JavaScript. The page also has "undo", because it comes right after logging.

Which question comes first follows from the last result of that game. Before that, from its mechanics, main and extra, because a game like The Crew is filed under trick-taking.

## Left out

Names for teams, roles, rounds, and a button for who lost. A crown for several people covers teams and a traitor. Pointing out a loser is no fun for the loser.
