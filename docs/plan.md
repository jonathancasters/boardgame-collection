# Plan for version 1

Features are described in `openspec/changes/`. This list holds the build order and the technical work around them.

## Built

- [x] Project setup: application, database, tests, Docker Compose and pipeline
- [x] `invites-and-access`, `game-catalogue`, `ratings`, `language-choice`, `play-logging`, `qr-codes`
- [x] `first-visit` (tour, light and dark look) and `statistics` (for the owner and friends), after the first feedback
- [x] `want-list` with Gamefound, `profile-pictures`, and the tour with the owner as guide
- [x] `play-journal`: games of others in an own journal, and the plus button
- [x] `game-suggestions`: what to play next with these people

## To go online

- [ ] Owner approves the features, then archive the changes in OpenSpec
- [x] First push, and a green pipeline on GitHub
- [ ] Domain active at Cloudflare
- [ ] Server, tunnel and nightly backup, with one restore tried out: [server.md](server.md)
- [ ] The whole journey on a real iPhone and Android phone, starting from a link in a chat app
- [ ] One printed QR code scanned with a phone, before printing them all

## Later

- [ ] BGG lookup, once the token arrives, with the cover of each game on its box
- [ ] Suggestions: what to sell
