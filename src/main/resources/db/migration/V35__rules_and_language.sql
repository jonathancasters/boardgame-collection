-- How to play it, and in which languages the box is. Both can stay empty.
alter table games
    add column rules_video text check (length(rules_video) <= 1000),
    add column languages text[] not null default '{}';
