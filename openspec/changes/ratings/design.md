# Design

## Context

People and games exist. A friend usually arrives by scanning a code, holding a phone in one hand.

## Goals / Non-Goals

**Goals:**
- Rate in two taps

**Non-Goals:**
- Comment threads
- Notifications

## Decisions

- **Ten large buttons instead of a slider.** A slider is hard to set exactly on a phone.
- **Four levels for how heavy a game felt, each one point of the BGG weight.** People answer in words, and the answers can still be compared with the weight.
- **Averages are calculated when needed.** One collection is small, so a stored average would only add a way to be wrong.
- **The database enforces one rating per person and game.** This also covers double taps.

## Risks / Trade-offs

- [Everyone sees each other's ratings, which may influence them] → Accepted, because it is a group of friends
