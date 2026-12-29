# Design

## Context

The public address is expected to be `games.jonathancasters.be`.

## Goals / Non-Goals

**Goals:**
- Codes that stay valid for years

**Non-Goals:**
- Label printer support

## Decisions

- **Short random codes in the address, such as `/g/k7m2xq`.** They do not change with the name, and are not a way to guess other games.
- **Codes hold no access rights.** A photo of a code gives nobody access.
- **Generated on the server as SVG.** They print sharply, and no outside service sees the addresses.
- **A public address is one that uses HTTPS and is not local.** Localhost, private network addresses and plain HTTP are refused.

## Risks / Trade-offs

- [The domain changes after printing] → Print only after the public address works, starting with a few test labels
