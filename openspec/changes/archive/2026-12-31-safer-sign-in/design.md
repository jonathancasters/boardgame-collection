# Design

## Decisions

- **The database keeps a BCrypt hash of the password**, only to notice a change at the start. The password itself stays a secret of the server. A hash that is slow to compute, because it also ends up in the backups.
- **Cookies start with `__Host-` when the address uses HTTPS.** Then another site on the same domain cannot plant one and act as the owner.
- **Files from anyone but the owner are refused before they are read.** A file is stored on disk before the app sees the form around it.
- **1000 threads instead of 200.** A visitor with 200 very slow requests could block everybody. A waiting thread costs little memory. The limit on processes in `compose.yaml` stays well above it.
- **Sign-ins of the owner are logged with the address of the visitor**, never with what was typed.
