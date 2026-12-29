# Board Game Collection Tracker

A small, non-commercial web app for one board game collection: mine. It helps me and a group of invited friends decide what to play from my own shelf.

> **Status:** in development. The design is done, and the code will be added here step by step.

## What it does

- Keeps track of the games and expansions I own, and how often I play them
- Lets invited friends scan a QR code on a game box and rate that game
- Shows which kinds of games the collection has many or few of
- Finds similar games within the collection
- Suggests which games to bring, based on who is coming

The app is invite-only. It has no ads, payments or donations.

## Use of BoardGameGeek data

Game information comes from the [BoardGameGeek XML API](https://boardgamegeek.com/using_the_xml_api). The app is meant to complement BoardGameGeek, not replace it.

- The API is used to search for a game by name and to show its name, image, player count, playtime, weight and mechanics.
- All requests come from the server, and results are cached to keep traffic low.
- Game pages link back to BoardGameGeek, and the app shows the "Powered by BGG" logo.
- BoardGameGeek data is not passed on to other applications or used to train AI models.
- The API token is kept on the server and is never part of this repository.

## Planned technology

- Kotlin and Spring Boot
- PostgreSQL
- Server-rendered pages with Thymeleaf and HTMX
- Docker Compose
- [OpenSpec](https://github.com/Fission-AI/OpenSpec) for writing and reviewing the specs before the code
