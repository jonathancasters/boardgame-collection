create table people (
    id         bigint generated always as identity primary key,
    name       text        not null check (name = btrim(name) and length(name) between 1 and 50),
    is_owner   boolean     not null default false,
    created_at timestamptz not null
);

-- "Anna" and "anna" are the same person
create unique index people_name on people (lower(name));
create unique index people_one_owner on people (is_owner) where is_owner;

-- The token is readable on purpose, so the owner can send a lost link again
create table invites (
    person_id    bigint primary key references people,
    token        text        not null unique,
    created_at   timestamptz not null,
    last_used_at timestamptz
);

create table sessions (
    token_hash   text primary key,
    person_id    bigint      not null references people,
    last_seen_at timestamptz not null,
    expires_at   timestamptz not null
);

create index sessions_person on sessions (person_id);
