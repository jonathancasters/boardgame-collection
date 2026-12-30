# Design

## Context

Ratings, plays and facts about games are all there. The shelf holds tens of games, so everything is computed when the page is opened.

## The formula

For a game that can be played, that nobody at the table gave 3 or lower, and that does not rest for more than half of the table:

```
points = joy - 3 × tired + 0.5 × variety
```

**Joy** is `0.7 × average + 0.3 × lowest` of what each person scores or is expected to score. The lowest counts extra, so nobody sits through a game they dislike.

**An expected score** is a weighted average of:

| Evidence | Value | Weight |
|---|---|---|
| How high this person usually scores | their average, pulled towards 6.5 as if they gave two more scores of 6.5 | 1 |
| Each game they scored | that score | likeness of the two games, squared |
| Each other person who scored this game | their score, corrected for how strict both are | 0.25, plus up to 1 for the same taste |

**Likeness** runs from 0 to 1: 0.5 for the same main mechanic, up to 0.3 for the complexity (nothing left at a difference of 2) and up to 0.2 for shared tags. Squaring makes one game that really looks like it count more than many that do a bit.

**The same taste** comes from the taste map: `certainty × (1 - difference / 4)`, and never below 0.

**Tired** is the average over the table of the part of the rest that is left, 0 for who is not resting.

**Variety** is the average over the table of `1 / (1 + plays in the past year)`. A score without a logged play counts as one play, because plays are only logged since 2027.

## Decisions

- **Rules instead of machine learning.** There are too few scores to learn from, and the owner wants to see why.
- **Two lists.** With one list, known favourites would push out everything new, because a guess is rarely a 9.
- **People who are not in the app only count for the number of players.** Nothing is known about them.
- **The question is in the address.** The back button works after looking at a game.
- **Only for the owner.** The reasons show who played what.
