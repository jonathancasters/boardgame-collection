# Design

## Decisions

- **No password.** A collection on BoardGameGeek is public, so its name is enough. The app remembers that name in the database for the next time.
- **Two requests for the collection, because BoardGameGeek calls expansions ordinary games in the first one.** One without expansions, one with only expansions. Both ask for owned games.
- **Details come twenty at a time, with a pause in between, and only for what is not on the shelf.** A hundred new games take about seven requests.
- **It runs in the background.** BoardGameGeek first answers 202 while it prepares a collection, which can take longer than a page may load. The page shows how far it is and refreshes itself. One import runs at a time.
- **The list waits in memory for a day.** After a restart the owner asks again. Only what the owner adds goes into the database.
- **Same path as adding by hand.** Every game goes through `Games.add`, so numbers stay unique and a game from the play journal moves to the shelf with its plays and score. Each game is saved on its own, so one refusal does not stop the others.
- **The main mechanic is a proposal.** BoardGameGeek does not say which mechanic matters most. A fixed table translates its mechanics to ours, and the most telling one wins: worker placement before dice. A mechanic that the owner renamed or deleted is not proposed.
- **Nothing is ticked at first.** A collection on BoardGameGeek is often out of date, and friends see a new game at once.
