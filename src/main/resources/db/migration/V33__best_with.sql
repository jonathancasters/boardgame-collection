-- Next to the average score, with how many players people like a game best or least
alter table bgg_scores rename to bgg_opinions;
alter table bgg_opinions add column best_with int[] not null default '{}', add column worst_with int[] not null default '{}';
-- So the app asks again right away
update bgg_opinions set asked_at = '2000-01-01';
