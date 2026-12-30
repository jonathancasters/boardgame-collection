# Design

## Context

Gamefound has a public API without a key that returns one campaign by the name in its address. It only knows campaigns that have started. BoardGameGeek access is still being requested.

## Decisions

- **A wish is not a game yet.** A game needs a main mechanic and gets a code, statistics and ratings. A wish often has only a name. When it arrives, the ordinary form for a new game opens with what is already known.
- **Only the campaign's name is taken from a pasted address.** The app always calls Gamefound itself, so an address can never make it visit another site.
- **The last answer from Gamefound is stored.** The page opens without waiting for Gamefound, and still shows the campaign when Gamefound is unreachable.
- **Running campaigns are refreshed a few times a day.** Nothing that the page shows changes after the end.
- **Links to price comparison sites are made from the name.** Reading their prices is not needed to answer "where can I buy it", and one of them asks programs to stay away from its search page.
- **One popup that asks for one thing.** What kind of wish it is decides which single field appears. The full form stays for later changes.
- **Three states instead of a separate list of doubts.** A doubt often becomes a plan, and then everything that was noted moves along.
- **Kickstarter is a link with a date.** It has no public API for campaigns, and its terms refuse programs that read its pages.
- **The expected date is free text.** Campaigns promise "spring 2027", not a day.
- **Pictures of campaigns are loaded from Gamefound.** Only the owner sees them, so no friend's visit becomes known there.
