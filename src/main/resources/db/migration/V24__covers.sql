-- The covers that came from BoardGameGeek. Without a picture, there was none when it was asked for.
create table covers (
    bgg_id   int primary key,
    picture  bytea,
    asked_at timestamptz not null
);
