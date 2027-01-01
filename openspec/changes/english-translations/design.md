# Design

## Decisions

- **DeepL and not a model on the server.** A few short texts a week do not justify the memory of a language model. Only `DeepL.kt` knows who translates, so another translator can take its place.
- **A translation belongs to the text, not to a game or a rating.** Another text has no translation yet, so it gets a new one by itself. A text that nobody uses any more is removed with its translation within a minute, also when it was a correction.
- **In the background, once a minute, at most twenty texts.** Saving a comment never waits for DeepL. New texts show as they were written until then.
- **Instructions in plain words.** DeepL follows up to ten, and works best with one wish per line, in English, about what to do. They ask for everyday British English, a friendly tone, room to rephrase what sounds stiff, and opinions that stay as strong as they were.
- **The name of the game goes along as context.** That is not translated, and helps DeepL to choose the right words. The name of the writer never goes along.
- **Plain translation as a way out.** When an account may not give instructions, the same text is sent without them.
- **DeepL finds the language.** A text that is in English already is remembered as such, and not sent again.
- **Two addresses.** Free and paid accounts have another one. The app tries the free one first, and the other when the key is refused.
- **Pauses.** An hour when DeepL does not answer or refuses the key, five minutes when it is busy, a day when the allowance is used up. A text that failed goes behind the new ones, so it cannot hold them up. An answer that cannot be used counts for the allowance, so that text waits a month.
- **Very short texts can be mistaken for English.** They then stay as they were written.
- **The key is a Docker secret that may be missing**, like the token of BoardGameGeek.
