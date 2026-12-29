create table plays (
    id         bigint generated always as identity primary key,
    game_id    bigint      not null references games,
    played_on  date        not null,
    times      int         not null check (times between 1 and 20),
    created_at timestamptz not null
);
create index plays_game on plays (game_id);

create table play_expansions (
    play_id      bigint references plays on delete cascade,
    expansion_id bigint references games,
    primary key (play_id, expansion_id)
);

create table play_players (
    play_id   bigint references plays on delete cascade,
    person_id bigint references people,
    primary key (play_id, person_id)
);
