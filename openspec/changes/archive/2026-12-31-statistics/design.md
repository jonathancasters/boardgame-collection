# Design

## Context

One collection, a handful of friends, and at first very few ratings and plays.

## Decisions

- **Calculated in Kotlin from the existing tables, on each visit.** The numbers are small, and nothing can get out of date.
- **Charts are SVG from the server, without a chart library.** Every value is also there as text, so the page works without JavaScript and for a screen reader.
- **Taste is the average difference in points.** It is easy to explain: "you differ by 0.7 points". A correlation needs far more ratings before it means anything.
- **People appear on the map from the first game in common.** A map that stays empty for weeks invites nobody to rate. Places that rest on fewer than three games are marked as a guess, pull less on the map, and never form a group.
- **A group only grows with someone who agrees with all of it.** Joining the two most alike groups step by step gives groups that are easy to explain, and there is no number of groups to choose.
- **Comparisons are shown for one person at a time.** With 20 friends there are 190 pairs, and nobody reads such a list.
- **The map is made with multidimensional scaling from a fixed starting position.** The same ratings always give the same map. The directions have no meaning, only the distances do.
- **Four felt levels of one point each on the BGG scale from 1 to 5.** That makes the comparison direct, although a felt complexity is never more exact than half a point.

- **Friends get their own class of numbers, `MyStatistics`.** The page for a friend never receives the owner's numbers, so a mistake in the page cannot show them.

## Risks / Trade-offs

- [With few ratings, a map suggests more than it knows] → Guesses are dotted, and do not count for groups and suggestions
