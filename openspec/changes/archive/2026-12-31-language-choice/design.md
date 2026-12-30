# Design

## Context

Texts are written in both languages from the first page on. This change adds choosing, detecting and remembering a language.

## Goals / Non-Goals

**Goals:**
- One set of pages for both languages

**Non-Goals:**
- Automatic translation

## Decisions

- **Text files per language.** Spring supports this directly, and a third language would only need one more file.
- **Addresses stay the same in both languages.** A printed QR code or shared link works for everyone, in their own language.

## Risks / Trade-offs

- [A text is forgotten in one language] → A test fails when a text is missing in English or Dutch
