-- What BoardGameGeek files a game under, in its own words. Empty until it was asked
alter table bgg_opinions add column categories text[], add column mechanisms text[];
update bgg_opinions set asked_at = '2000-01-01';
alter table wishes add column categories text[] not null default '{}';
alter table wishes rename column mechanics to mechanisms;
update wishes set facts_for = null;

-- The number leads to the explanation on BoardGameGeek
create table bgg_terms (
    kind   text not null check (kind in ('CATEGORY', 'MECHANISM')),
    name   text not null,
    bgg_id integer not null,
    primary key (kind, name)
);

-- The owner does not choose these himself any more
alter table games drop column mechanic_id;
drop table game_extra_mechanics;
drop table mechanics;
