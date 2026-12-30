-- One playtime becomes a range. A game with one number always takes that long.
alter table games rename column playtime_minutes to min_playtime;
alter table games add column max_playtime int check (max_playtime between 1 and 6000);
update games set max_playtime = min_playtime;
alter table games
    add constraint games_playtime_complete check ((min_playtime is null) = (max_playtime is null)),
    add constraint games_playtime_order check (min_playtime <= max_playtime);
