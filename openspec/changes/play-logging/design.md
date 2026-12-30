# Design

## Context

Games, expansions and people exist. Only the owner logs plays.

## Goals / Non-Goals

**Goals:**
- Log a play in one tap for the common case

**Non-Goals:**
- Timers
- Sharing plays with BGG

## Decisions

- **A record holds one group's plays of a game on a date.** Several records per date are allowed, so the player groups stay separate for the later "what to bring" feature.
- **"Played today" opens a pop-up with the same form as the page behind it.** Without JavaScript, the link opens that page.
- **Photos are drawn again before they are stored.** That turns them upright, makes them small enough for a phone, and drops the location. JPEG and PNG only: iPhones convert their own format when the form asks for JPEG.
- **The start date is a setting, and tests use a fixed clock.** A trial run before New Year stays possible.
- **Today follows the Europe/Brussels time zone.** A play logged at 00:30 gets the new date, and the owner can change it to the evening before.

## Risks / Trade-offs

- [Players are often skipped] → The pop-up asks for them first, with the most recent players in front
