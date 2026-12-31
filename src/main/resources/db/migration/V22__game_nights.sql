create table game_nights (
    id         bigint generated always as identity primary key,
    held_on    date        not null,
    starts_at  time,
    place      text check (place = btrim(place) and length(place) between 1 and 50),
    note       text check (note = btrim(note) and length(note) between 1 and 300),
    created_at timestamptz not null
);

-- The owner is always there, so only friends are in here
create table night_guests (
    night_id  bigint references game_nights on delete cascade,
    person_id bigint references people,
    answer    text check (answer in ('YES', 'MAYBE', 'NO')),
    primary key (night_id, person_id)
);

create table night_games (
    night_id bigint references game_nights on delete cascade,
    game_id  bigint references games on delete cascade,
    added_at timestamptz not null,
    primary key (night_id, game_id)
);

create table night_votes (
    night_id  bigint,
    game_id   bigint,
    person_id bigint references people,
    primary key (night_id, game_id, person_id),
    foreign key (night_id, game_id) references night_games on delete cascade
);
