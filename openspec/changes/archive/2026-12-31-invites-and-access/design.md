# Design

## Context

The first feature to be built. The app becomes reachable from the internet, with traffic passing through Cloudflare, which handles HTTPS.

## Goals / Non-Goals

**Goals:**
- One-tap access for friends
- Safe defaults: a new page is private unless opened on purpose

**Non-Goals:**
- Social logins
- Several owners

## Decisions

- **A page with a "Continue as Anna" button.** Signing in at once was considered, but the link would then be lost inside a chat app's own browser, and link previews would count as visits. The token stays in the address until the button is pressed, and the page sends no referrer.
- **Random 256-bit tokens, stored readable.** The owner can send a lost link again. A leaked link only gives access to a game list and one person's ratings, and it can be replaced.
- **Sessions are stored in the database.** Replacing a link can end every session, and restarts do not sign people out. The app keeps its own small sessions table with a hash of the cookie, because Spring's sessions do not renew the cookie on each visit. A visit within an hour of the last one changes nothing, to save writes. Visitors who are not signed in get no session at all.
- **The owner is a row in the people table.** Username and password come from the settings file on the server, next to the database password, and are never stored in the database. A hash in the settings was considered, but anyone who can read that file can already read the database. The app requires a password of at least 14 characters.
- **Login attempts are counted per client address from Cloudflare.** Behind the tunnel every visitor seems to have the same address. The Cloudflare header is only trusted for traffic that comes through the tunnel.
- **Standard protections stay on.** CSRF protection also covers HTMX requests, signing in always issues a new session ID, and an expired session causes a full page load instead of a login page inside a fragment.
- **Deny by default.** Open pages are listed explicitly. The health check and static files are open too, and hold no collection information.

## Risks / Trade-offs

- [Database backups contain working links] → Keep backups private, and replace the links if a backup leaks
- [A friend forwards their link] → The owner sees when it was last used and can replace it
- [iPhone home screen apps do not share the login with Safari] → Pasting the link once solves it. Test on a real iPhone before inviting friends
