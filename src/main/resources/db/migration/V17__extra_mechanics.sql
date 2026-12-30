create table game_extra_mechanics (
    game_id     bigint references games on delete cascade,
    mechanic_id bigint references mechanics,
    primary key (game_id, mechanic_id)
);
