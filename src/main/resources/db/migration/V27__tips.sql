-- A game that a friend thinks the owner should look at
create table tips (
    id         bigint generated always as identity primary key,
    person_id  bigint      not null references people on delete cascade,
    name       text        not null check (name = btrim(name) and length(name) between 1 and 150),
    bgg_id     int check (bgg_id > 0),
    reason     text check (length(reason) between 1 and 300),
    -- The owner took it along or said no. The friend does not see which.
    is_handled boolean     not null default false,
    created_at timestamptz not null
);
create index tips_person on tips (person_id);

-- The wish stays when the friend takes the tip back
alter table wishes add column tip_id bigint references tips on delete set null;
create index wishes_tip on wishes (tip_id);
