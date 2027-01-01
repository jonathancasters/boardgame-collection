# Design

## Decisions

- **The token is a Docker secret that may be missing.** `compose.yaml` points to an empty file until `server/secrets.sh bgg` has stored a token, so an update never stops a server without one.
- **A search is two requests.** BoardGameGeek answers a search with hundreds of names and nothing else. The twenty closest names are asked for in one go, and the ones that most people rated come first. Choosing one then needs no request at all.
- **Answers are kept for a day, in memory.** What the owner saves is in the database. The rest does not have to survive a restart.
- **The form is the only way in.** The owner sees what comes from BoardGameGeek before it is saved, and what was filled in before stays.
- **The owner still chooses the main mechanic.** BoardGameGeek lists up to ten for a game and does not say which one matters. They stand next to the field as help.
- **Covers are fetched in the background, once a minute, and kept in the database.** Browsers of friends never ask BoardGameGeek for anything, and one backup holds everything. A cover belongs to a number, so another number brings another cover.
- **A busy BoardGameGeek is normal.** It then answers 202, 429 or 5xx. A search tries again twice. The covers wait for an hour. A game without a usable picture gets another chance the next day.
- **One strange game does not stop the others.** When an answer about twenty games cannot be read, the covers are asked for one by one until the strange one is found.
- **Choosing a result sends the form along.** What was typed but not saved yet is then still there. Without JavaScript the search itself opens a fresh form, so it comes first.
- **The form remembers which game filled it in.** After a wrong choice, the values of that game make room for those of the right one.
- **The token only goes to boardgamegeek.com.** Pictures come from another address, so they are asked for without it. Redirects are not followed.
