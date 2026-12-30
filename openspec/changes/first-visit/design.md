# Design

## Context

Friends come in on a phone, often standing next to the shelf.

## Decisions

- **The tour is a page of its own with four cards, not bubbles on top of the real pages.** Bubbles that point at buttons break when a page changes, and hide what they explain.
- **An invitation on the shelf instead of starting the tour by itself.** Someone who scanned a box wants to see that game.
- **Whether the invitation was answered is stored with the person.** It then stays away on a second phone too.
- **The look is stored in a cookie on the device, not with the person.** People may want a dark phone and a light laptop.
- **One button with two states instead of a third choice "automatic".** Until someone taps it, the app follows the device, and nobody needs a setting for that.
- **The server writes the look into the page.** The page then never flashes in the wrong colours.
