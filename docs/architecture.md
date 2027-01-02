# Architecture

Technical choices for the app. What the app does is described in `openspec/`, and the build order is in [plan.md](plan.md).

## Building blocks

| Part | Choice | Why |
| --- | --- | --- |
| Backend | Kotlin with Spring Boot, on Java 25 | Most of the work is domain logic |
| Expected errors | Arrow `Either` and `raise` | A refused name or a wrong password is a normal answer, not an exception |
| Pages | Thymeleaf with HTMX | One project to maintain, no separate frontend build |
| Styling | One own stylesheet: cosy, warm wood and lamplight, with a light and a dark version | Full control over the look on phones, without a build step |
| Database | PostgreSQL, schema managed by Flyway | The schema only changes through reviewed migrations |
| Tests | JUnit with Testcontainers and a fixed clock | Tests run against a real PostgreSQL and do not depend on today's date |
| Checking the tests | PIT mutation testing, `./gradlew mutationTest` | Shows code that could break without a test noticing |
| Running it | Docker Compose | The laptop and the server run the same setup |
| Pipeline | GitHub Actions on standard runners | Runs the build and tests on every push |

## Rules

- Every scenario in the specs has a test that names it with `@Covers`. The build fails when one is missing.
- Code is grouped per feature (`people`, `access`, `games`, `ratings`, `plays`, `statistics`, `suggestions`, `loans`, `interest`, `nights`, `stopwatch`, `wishes`, `tips`, `gifts`, `visits`, `notifications`, `tour`, `qrcodes`, `bgg`, `language`, `translation`), not per layer. A feature holds its domain types, its SQL and its pages. There are no separate service, repository-interface or DTO layers, because they would only pass calls on.
- Domain types carry the rules: `PersonName` cannot be empty, and only a `Friend` can have an invite.
- Exceptions are for bugs and a database that is down.
- One command starts the app and its database. Data is kept when containers are rebuilt.
- Pages work as plain forms. HTMX only makes small updates smoother.
- Search and filters are part of the address, so the back button works.
- The app is installable from the browser on Android and iOS.
- All visible text comes from two files: `src/main/resources/messages_nl.properties` (Dutch, the default) and `messages.properties` (English). A test checks that both hold the same texts.
- Charts are SVG made on the server, without a chart library. Every value is also there as text.
- Photos are stored in the database, so one backup holds everything. They are made smaller and lose their hidden data before they are stored.
- The want list asks Gamefound about campaigns through its [public API](https://help.gamefound.com/article/425-gamefound-public-api), which needs no key. Tests use a stand-in for it. Campaign pictures are the only thing a page loads from another website, and only the owner sees them.
- BoardGameGeek is asked through its [XML API](https://boardgamegeek.com/using_the_xml_api), only by the server and as little as possible. Covers are kept in the database, so browsers never load anything from BoardGameGeek. Tests use a stand-in for it.
- Descriptions and comments are translated by [DeepL](https://developers.deepl.com/api-reference/translate), in the background and once per text. How it should sound is in `DeepL.kt`, in plain words. Tests use a stand-in for it.
- Notifications use [Web Push](https://www.rfc-editor.org/rfc/rfc8291), encrypted and signed by the app itself. The key for that is made at the first start and kept in the database. A device belongs to a session, so whoever signs out hears nothing more. Messages only go to the known services of browser makers, because the address comes from the browser. Tests use a stand-in phone that decrypts what arrives.
- Passwords are Docker secrets: files in the folder `secrets`, which Git ignores. Each container only gets its own, and `docker inspect` does not show them. Other settings are in `.env`. The app refuses to start when one is missing, and names it.
- The health check shows whether the app can reach its database, without details.
- Ports are bound to localhost. The public address goes through a proxy or tunnel in front of the app.
- The app trusts forwarded headers (client address, HTTPS) only when it is told that a proxy stands in front of it.

## Why HTMX and not React

The app is mostly lists, forms and rating buttons. React would add a JSON API and a second build. How good the app looks depends on the stylesheet, not on this choice. Offline use and app stores are not needed.

Some later screens may need a small script of their own: dragging games in the want list, the overview grid. Reconsider React only if several screens need that much.
