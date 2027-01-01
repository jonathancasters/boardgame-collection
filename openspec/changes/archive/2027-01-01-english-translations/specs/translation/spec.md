# translation Specification

## Purpose

Lets everybody write in their own language, and lets friends who read English follow along.

## ADDED Requirements

### Requirement: Read in English
The system SHALL show descriptions of games and comments with a score in English to everybody who uses the app in English. It says that the text is a translation, and shows the original when asked. Everybody else reads the original.

#### Scenario: English friend
- **WHEN** the owner describes Azul in Dutch, and a friend who uses the app in English opens it
- **THEN** they read the description in English, and one tap shows the Dutch one

#### Scenario: Comment of a friend
- **WHEN** a friend writes a comment in Dutch
- **THEN** others who use the app in English read it in English

#### Scenario: Dutch friend
- **WHEN** a friend who uses the app in Dutch opens Azul
- **THEN** they read everything as it was written

#### Scenario: Written in English
- **WHEN** a friend writes a comment in English
- **THEN** it is shown as it was written, and nothing calls it a translation

### Requirement: Sound like a person
The system SHALL ask for natural British English, where the translation may differ from the original words to sound right, and the opinion stays the same.

#### Scenario: Sounds natural
- **WHEN** a text is translated
- **THEN** the translator knows which game it is about, and that it is a friendly text in British English

#### Scenario: Name stays here
- **WHEN** a comment of Anna is translated
- **THEN** the translator does not get the name of Anna

### Requirement: Keep up with changes
The system SHALL translate a text again when it changes, and MUST NOT keep the translation of a text that is gone.

#### Scenario: Another comment
- **WHEN** a friend changes their comment
- **THEN** the new one is shown as it was written until its translation is ready, and never the old translation

#### Scenario: Comment is gone
- **WHEN** a friend removes their rating
- **THEN** the translation of their comment is removed too

### Requirement: Improve a translation
The system SHALL let the owner change the English text. That one stays until the original changes.

#### Scenario: Better words
- **WHEN** the owner improves the translation of a comment
- **THEN** everybody who reads English sees the words of the owner

#### Scenario: Nothing left
- **WHEN** the owner empties the translation and saves
- **THEN** it is not saved, and the page asks for a text

### Requirement: Do without a translator
The system SHALL show the original as long as there is no translation, and keep working when the translator is away, refuses, or was never set up.

#### Scenario: DeepL is away
- **WHEN** the translator does not answer
- **THEN** everybody reads the original, and the translation comes later

#### Scenario: No key
- **WHEN** the owner never set up a translator
- **THEN** no text leaves the app, and everybody reads the original

#### Scenario: Allowance is used up
- **WHEN** the free allowance is used up
- **THEN** what was translated stays, and new texts are shown as they were written
