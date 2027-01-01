-- How long it took, all times of this play together
alter table plays add column minutes int check (minutes between 1 and 1440);

-- The game that is on the table now. There is only one, and it goes away when its play is saved.
create table stopwatch (
    is_only       boolean primary key default true check (is_only),
    game_id       bigint      not null references games on delete cascade,
    player_ids    bigint[]    not null,
    expansion_ids bigint[]    not null,
    started_at    timestamptz not null,
    ended_at      timestamptz
);
create index stopwatch_game on stopwatch (game_id);
