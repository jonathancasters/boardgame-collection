-- Who would like to play which game. A later play with them answers it, so nothing has to be removed then.
create table play_interest (
    person_id  bigint references people,
    game_id    bigint references games on delete cascade,
    since      date        not null,
    created_at timestamptz not null,
    primary key (person_id, game_id)
);
