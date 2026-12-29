create table mechanics (
    id      bigint generated always as identity primary key,
    name_en text check (name_en = btrim(name_en) and length(name_en) between 1 and 50),
    name_nl text check (name_nl = btrim(name_nl) and length(name_nl) between 1 and 50),
    check (name_en is not null or name_nl is not null)
);
create unique index mechanics_name_en on mechanics (lower(name_en));
create unique index mechanics_name_nl on mechanics (lower(name_nl));

create table tags (
    id      bigint generated always as identity primary key,
    name_en text check (name_en = btrim(name_en) and length(name_en) between 1 and 50),
    name_nl text check (name_nl = btrim(name_nl) and length(name_nl) between 1 and 50),
    check (name_en is not null or name_nl is not null)
);
create unique index tags_name_en on tags (lower(name_en));
create unique index tags_name_nl on tags (lower(name_nl));

insert into mechanics (name_en, name_nl) values
    ('Worker placement', 'Worker placement'),
    ('Engine building', 'Engine building'),
    ('Deck building', 'Deckbuilding'),
    ('Tile placement', 'Tegels leggen'),
    ('Area control', 'Gebieden veroveren'),
    ('Drafting', 'Drafting'),
    ('Dice', 'Dobbelstenen'),
    ('Trick-taking and card play', 'Slagen en kaarten'),
    ('Cooperative', 'Coöperatief'),
    ('Social deduction', 'Bluffen en ontmaskeren'),
    ('Other', 'Andere');

insert into tags (name_en, name_nl) values
    ('Beginners', 'Beginners'),
    ('Family', 'Familie'),
    ('Party', 'Feestje'),
    ('Two players', 'Twee spelers'),
    ('Big group', 'Grote groep');

-- An expansion is a game with a base game. The two generated columns let the database
-- refuse an expansion of an expansion.
create table games (
    id                 bigint generated always as identity primary key,
    base_game_id       bigint,
    is_expansion       boolean generated always as (base_game_id is not null) stored,
    base_is_expansion  boolean generated always as (case when base_game_id is not null then false end) stored,
    name               text        not null check (name = btrim(name) and length(name) between 1 and 150),
    mechanic_id        bigint references mechanics,
    min_players        int check (min_players between 1 and 99),
    max_players        int check (max_players between 1 and 99),
    playtime_minutes   int check (playtime_minutes between 1 and 6000),
    weight             numeric(3, 2) check (weight between 1 and 5),
    bgg_id             int unique check (bgg_id > 0),
    created_at         timestamptz not null,
    unique (id, is_expansion),
    foreign key (base_game_id, base_is_expansion) references games (id, is_expansion),
    check (is_expansion or mechanic_id is not null),
    check ((min_players is null) = (max_players is null)),
    check (min_players <= max_players)
);
create index games_base on games (base_game_id);

-- Owning a game is separate from the game, so a wanted game can later exist without being owned
create table collection_items (
    game_id  bigint primary key references games on delete cascade,
    status   text        not null check (status in ('OWNED', 'FOR_SALE', 'SOLD')),
    added_at timestamptz not null
);

create table game_tags (
    game_id bigint references games on delete cascade,
    tag_id  bigint references tags,
    primary key (game_id, tag_id)
);
