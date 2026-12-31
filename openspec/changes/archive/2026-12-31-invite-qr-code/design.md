# Design

## Decisions

- **The code holds the same personal link**, so replacing or removing the link also ends the code. A second kind of link would need its own rules.
- **It opens in a pop-up when the owner asks for it**, so nothing else covers it and the friend sees only what to scan. Whoever takes a picture of the code can sign in as that friend.
- **The server draws it as SVG**, like the codes for the boxes. The link never goes to a service of somebody else.
- **Always dark on white**, also in the dark look, because many cameras cannot read it the other way around.
