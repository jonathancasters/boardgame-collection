-- A guest can bring a game of their own, which is not on the shelf
alter table night_games add column brought_by bigint references people on delete cascade;
