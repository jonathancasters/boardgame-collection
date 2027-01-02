# Board Game Collection Tracker

A small, non-commercial web app for one board game collection: mine. It helps me and a group of invited friends decide what to play from my own shelf.

> **Status:** in use, and still growing. See the [changelog](CHANGELOG.md).

## What it does

- Keeps track of the games and expansions I own, and how often I play them
- Fills in what BoardGameGeek knows about a game, and shows its cover
- Lets you write in your own language, and friends read it in English
- Lets invited friends scan a QR code on a game box and rate that game
- Shows which kinds of games the collection has many or few of
- Finds similar games within the collection
- Suggests which games to bring, based on who is coming
- Plans game nights, where friends say if they come and vote for what they want to play
- Remembers who borrowed a game

The app is invite-only. It has no ads, payments or donations.

## Use of BoardGameGeek data

Game information comes from the [BoardGameGeek XML API](https://boardgamegeek.com/using_the_xml_api). The app is meant to complement BoardGameGeek, not replace it.

- The API is used to search for a game by name and to show its name, image, player count, playtime, complexity, categories and mechanisms.
- All requests come from the server, and results are cached to keep traffic low.
- Game pages link back to BoardGameGeek, and the app shows the "Powered by BGG" logo.
- BoardGameGeek data is not passed on to other applications or used to train AI models.
- The API token is kept on the server and is never part of this repository.

## Run it on your own computer

You need Docker.

```bash
cp .env.example .env    # then fill in your names
server/secrets.sh       # makes the passwords, in a folder that Git ignores
docker compose up --build --watch
```

Open <http://localhost:8080> and sign in through "I'm the owner". To put it online for your own collection, see [docs/setup.md](docs/setup.md).

### Changing the texts

All texts are in [`messages_nl.properties`](src/main/resources/messages_nl.properties) (Dutch) and [`messages.properties`](src/main/resources/messages.properties) (English). Change the part after `=`, keep `{0}` where it stands, and use ’ instead of '. With `--watch`, the app rebuilds by itself.

## Work on the code

You need Java 25 and Docker. The tests start their own database.

```bash
./gradlew build          # compile and run all tests
./gradlew mutationTest   # check how good the tests are, takes several minutes
```

What changed in each version is in the [release notes](CHANGELOG.md). What the app does is described in [openspec](openspec), how it is built in [docs/architecture.md](docs/architecture.md), and what comes next in [docs/plan.md](docs/plan.md).

## Technology

- Kotlin and Spring Boot
- PostgreSQL
- Server-rendered pages with Thymeleaf and HTMX
- Docker Compose
- [OpenSpec](https://github.com/Fission-AI/OpenSpec) for writing and reviewing the specs before the code

## License

[MIT](LICENSE): use it, change it and share it. Three things are not part of that: the portraits in `src/main/resources/static/img/owner` are of the owner, so replace them with your own, the fonts have [their own license](src/main/resources/static/fonts/LICENSE.txt), and the "Powered by BGG" logo belongs to BoardGameGeek.
