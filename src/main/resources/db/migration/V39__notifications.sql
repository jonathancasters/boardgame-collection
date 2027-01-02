-- While we try it out, only for some friends
alter table people add column tries_notifications boolean not null default false;

-- Belongs to a session, so a device that signed out hears nothing more
create table notified_devices (
    token_hash text primary key references sessions on delete cascade,
    address    text        not null unique,
    key        bytea       not null,
    secret     bytea       not null,
    topics     text[]      not null,
    language   text        not null,
    created_at timestamptz not null
);

-- How the services of the browsers know that a message comes from this app
create table push_sender (
    is_only     boolean primary key default true check (is_only),
    private_key bytea not null,
    public_key  bytea not null
);

-- Until when new games were announced
create table new_games_news (
    is_only    boolean primary key default true check (is_only),
    told_until timestamptz not null
);
