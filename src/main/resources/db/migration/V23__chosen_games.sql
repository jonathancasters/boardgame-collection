-- The owner decides what is really played, after the votes
alter table night_games add column chosen boolean not null default false;
