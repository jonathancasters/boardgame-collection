# Design

## Context

Builds on `invites-and-access`. Cover images wait for BGG lookup, so that phones do not load pictures directly from BGG.

## Goals / Non-Goals

**Goals:**
- Fast entry on a phone
- A model that BGG data can fill in later

**Non-Goals:**
- Importing an existing BGG collection
- Uploading image files

## Decisions

- **Expansions are games with an optional base game.** They share all fields and can be rated the same way. Filters use the base game's own values.
- **Ownership is a separate record.** A wanted game can later use the same game record without being owned.
- **BGG fields are stored apart from our own.** This keeps BGG data unchanged and makes a refresh safe.
- **A designed box instead of a cover.** Each game stands on a wooden shelf as a box with its name, in the colour of its main mechanic, so the list looks finished without images.
- **Filters are part of the address.** The back button and shared links then work as expected.

## Risks / Trade-offs

- [Typing in a whole collection is slow] → Require two fields only, and complete the rest once BGG lookup works
