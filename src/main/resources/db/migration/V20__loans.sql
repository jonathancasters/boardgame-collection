-- Who has a game at home now. The row goes away when the game is back.
create table loans (
    game_id   bigint primary key references games on delete cascade,
    person_id bigint references people,
    -- Someone who is not in the app
    name      text check (name = btrim(name) and length(name) between 1 and 50),
    since     date not null,
    check ((person_id is null) <> (name is null))
);
