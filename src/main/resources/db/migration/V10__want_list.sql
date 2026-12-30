create table wishes (
    id           bigint generated always as identity primary key,
    name         text        not null check (name = btrim(name) and length(name) between 1 and 150),
    bgg_id       int check (bgg_id > 0),
    base_game_id bigint references games on delete set null,
    stage        text        not null check (stage in ('WANTED', 'ON_ITS_WAY')),
    expected     text check (length(expected) between 1 and 50),
    note         text check (length(note) between 1 and 1000),
    shops        text[]      not null,
    campaign     text,
    created_at   timestamptz not null
);

-- The last answer from Gamefound, by the part of the address that names the campaign
create table campaigns (
    path      text primary key,
    name      text not null,
    maker     text,
    picture   text,
    starts_at timestamptz,
    ends_at   timestamptz
);
