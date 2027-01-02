# Design

## Few questions to BoardGameGeek

The app searches after three letters, and only when somebody stops typing for a moment. Answers are kept for a day, as for the owner. Guests get at most two questions at once, one try each, and nothing for a minute after a question that failed. So they never wait long, and never use up what BoardGameGeek allows the owner. When it is away, bringing a game works as before. The app asks before it opens a transaction, because the others should not wait for BoardGameGeek.

## The link belongs to the evening

`night_games.linked_to` points to `linked_games`, with what BoardGameGeek said. The row in `games` does not change, because that can be a game in the journal of the owner. A friend should not change that, and should not see what the owner typed there.

So a game that the owner sold looks like any other on the list. It has its cover and its link too.

## Covers

They come from the same job as for the shelf, within a minute. A game that a guest brings has its cover under the address of the evening, so only who is invited can see it, and only while that guest comes. The list of suggestions has no pictures, because those would come from BoardGameGeek straight to the phone of a friend.

## The form

The button stands next to the name. Suggestions come a second later, and would otherwise push it away while somebody reaches for it.
