# Design

- **Order of the ideas**: the score that the friend is expected to give (`Expectations`, as for a game night) plus 2 points for what the owner wants most of all. So a favourite wins, unless the friend would clearly dislike it. An expansion counts as its base game, because that is what gets played.
- **What a wish looks like**: a wish has no mechanics or complexity. `WishFacts` asks BoardGameGeek once for each number and keeps the answer with the wish, so a friend never waits for it. Its names for mechanics are translated to ours in `GiftIdeas.kt`. A wish without a number gets the usual score of that friend.
- **Price**: typed by the owner, in whole euros. bordspelprijzen.nl has no API, and BoardGameGeek has no shop prices.
- **Surprise**: `gifts` is never read in a page of the owner. When a wish leaves the list, the gift keeps its name, so the friend can be warned.
