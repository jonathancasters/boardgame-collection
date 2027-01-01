-- The average score on BoardGameGeek, for the games on the shelf
create table bgg_scores (
    bgg_id   int primary key,
    score    numeric(4, 2),
    asked_at timestamptz not null
);
