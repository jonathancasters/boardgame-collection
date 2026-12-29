# Architecture

Technical choices for the app. What the app does is described in `openspec/`, and the build order is in [plan.md](plan.md).

## Building blocks

| Part | Choice | Why |
| --- | --- | --- |
| Backend | Kotlin with Spring Boot, on Java 25 | Most of the work is domain logic |
| Pages | Thymeleaf with HTMX | One project to maintain, no separate frontend build |
| Styling | One own stylesheet: cosy, warm wood and lamplight, with a light and a dark version | Full control over the look on phones, without a build step |
| Database | PostgreSQL, schema managed by Flyway | The schema only changes through reviewed migrations |
| Tests | JUnit with Testcontainers and a fixed clock | Tests run against a real PostgreSQL and do not depend on today's date |
| Checking the tests | PIT mutation testing, `./gradlew mutationTest` | Shows code that could break without a test noticing |
| Running it | Docker Compose | The laptop and the server run the same setup |
| Pipeline | GitHub Actions on standard runners | Runs the build and tests on every push |

## Rules

- Every scenario in the specs has a test that names it with `@Covers`. The build fails when one is missing.
- Code is grouped per feature (`people`, `games`, `ratings`, `plays`), not per layer.
- One command starts the app and its database. Data is kept when containers are rebuilt.
- Pages work as plain forms. HTMX only makes small updates smoother.
- Search and filters are part of the address, so the back button works.
- The app is installable from the browser on Android and iOS.
- All visible text comes from the English and Dutch text files.
- Secrets come from a local `.env` file that Git ignores. The app refuses to start when one is missing, and names it.
- The health check shows whether the app can reach its database, without details.
- Ports are bound to localhost. The public address goes through Cloudflare Tunnel.
- The app trusts forwarded headers (client address, HTTPS) only from the tunnel.

## Why HTMX and not React

The app is mostly lists, forms and rating buttons. React would add a JSON API and a second build. How good the app looks depends on the stylesheet, not on this choice. Offline use and app stores are not needed.

Some later screens may need a small script of their own: dragging games in the want list, the overview grid, and choosing who comes for "what to bring". Reconsider React only if several screens need that much.
