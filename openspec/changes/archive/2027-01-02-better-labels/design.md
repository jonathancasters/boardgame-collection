# Design

## Codes

`mechanics.code` is the name that the code uses, such as `DICE`. It never changes and the owner does not see it. Labels that the owner made have none. The first eleven get theirs by number, because V2 gave them out in order, so a renamed one is found too. "Good for" labels need no code: nothing in the app depends on them.

## Migration

V32 only changes a name or an explanation that is still word for word what the app came with, and only when no other label has the new name. It never touches a game.

## Other

`Game.kind` is the main mechanic, or nothing for "Other". Comparing games and favourite mechanics use `kind`, and the shelf, the filter and the page of a game keep using the mechanic itself.

## BoardGameGeek

`BggMechanics.kt` has the full names instead of a part of them, so "Semi-Cooperative Game" is not taken for a cooperative one. A name that BoardGameGeek changes is no longer recognised. Then a gift idea has one reason less, and nothing breaks.
