-- What BoardGameGeek said about a game that a guest brings. It stays apart from games, because the owner can have the same one in his journal.
create table linked_games (
    bgg_id       int primary key,
    name         text not null,
    min_players  int,
    max_players  int,
    min_playtime int,
    max_playtime int,
    complexity   numeric(3, 2)
);
alter table night_games add column linked_to int references linked_games;
