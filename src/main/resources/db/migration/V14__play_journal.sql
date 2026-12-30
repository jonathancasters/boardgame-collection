-- A game that is not in the collection is a game of someone else. Only its name is known, so it has no mechanic.
alter table games drop constraint games_check;

alter table plays add column place text check (place = btrim(place) and length(place) between 1 and 50);
