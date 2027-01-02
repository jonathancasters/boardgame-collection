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

-- From before, when guests could only paste an address
insert into linked_games (bgg_id, name) select distinct g.bgg_id, g.name from games g join night_games n on n.game_id = g.id where n.brought_by is not null and g.bgg_id is not null;
update night_games n set linked_to = g.bgg_id from games g where g.id = n.game_id and n.brought_by is not null and g.bgg_id is not null;
