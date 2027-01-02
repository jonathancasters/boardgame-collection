# Design

## Votes

On BoardGameGeek people vote for each number of players: best, recommended or not recommended. A number is best when that answer got the most votes, and less fun when more than half says not recommended. Below five votes, or for "more than the box says", the app says nothing. Numbers that the box does not allow are kept but not shown, because the owner can still correct the box. The app names BoardGameGeek as the source, on the shelf only when you point at it.

## Keep it with the scores

The answer that the app already asks for once a month has these votes too, so BoardGameGeek gets no extra question. `bgg_scores` becomes `bgg_opinions`. V33 makes the app ask once more right away.

## Points

Half a point more when the number is ideal, and one and a half less when it is less fun. So a favourite can still win with the wrong number, and the reason is next to it. When the game needs an expansion for this many people, the votes say nothing, because they are about the game alone.
