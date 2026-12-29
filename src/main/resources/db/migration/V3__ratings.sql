create table ratings (
    game_id   bigint      not null references games,
    person_id bigint      not null references people,
    score     int         not null check (score between 1 and 10),
    comment   text check (length(comment) between 1 and 1000),
    rated_at  timestamptz not null,
    primary key (game_id, person_id)
);
create index ratings_person on ratings (person_id);
