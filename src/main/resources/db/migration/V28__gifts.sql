-- What a wish costs about, in euro, and whether the owner wants it most of all
alter table wishes add column price int check (price between 1 and 5000);
alter table wishes add column is_favourite boolean not null default false;

-- What BoardGameGeek says about the game with this number, to compare it with what friends like
alter table wishes add column facts_for int;
alter table wishes add column min_players int;
alter table wishes add column max_players int;
alter table wishes add column complexity numeric(3, 2);
alter table wishes add column mechanics text[] not null default '{}';

-- What a friend is going to give. The owner never sees this. The name stays when the wish leaves the list.
create table gifts (
    id         bigint generated always as identity primary key,
    person_id  bigint      not null references people on delete cascade,
    wish_id    bigint unique references wishes on delete set null,
    name       text        not null,
    created_at timestamptz not null
);
create index gifts_person on gifts (person_id);
