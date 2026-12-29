# Plan for version 1

Features are described in `openspec/changes/`. This list holds the build order and the technical work around them.

## Online before New Year

- [x] Project setup: application, database, tests, Docker Compose and pipeline
- [ ] `invites-and-access`
- [ ] Server: Linux VM on Proxmox running the app
- [ ] Backup: a database dump every night, copied off the server, and one restore tested
- [ ] Domain active at Cloudflare, then the tunnel for `games.jonathancasters.be`
- [ ] `game-catalogue`
- [ ] `ratings`
- [ ] `language-choice` (texts are written in both languages from the first page on)

## Right after

- [ ] `play-logging`, in the first week of January. Plays from 1 January can be added later
- [ ] `qr-codes`, once the public address has proved stable
- [ ] BGG lookup, once the token arrives

These move forward if the first list is done early.
