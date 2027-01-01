-- A translation belongs to a text, wherever that text is used. Another text gets another translation.
create table translations (
    id       bigint generated always as identity primary key,
    original text        not null,
    -- The one it is written in. Empty as long as it is not translated.
    language text,
    -- Empty for a text that is in English already
    english  text check (length(english) between 1 and 3000),
    asked_at timestamptz not null,
    check (english is null or language is not null)
);
create unique index translations_original on translations (md5(original));
