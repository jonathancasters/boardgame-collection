-- "place" is where a play was, so the place somebody took is called "finish". The first one won.
alter table play_players
    add column finish integer check (finish >= 1),
    add column points integer,
    -- Otherwise it followed from the points, and follows them again after a correction
    add column finish_given boolean not null default false;

alter table plays
    add column outcome text check (outcome in ('COMPETED', 'WON_TOGETHER', 'LOST_TOGETHER', 'SCORED_TOGETHER')),
    -- Of everyone together, against the game
    add column shared_points integer,
    -- People who are not in the app. They count for how hard it was to win
    add column others integer not null default 0 check (others >= 0),
    add column others_won integer not null default 0 check (others_won between 0 and others);

-- Empty until somebody says which score is the best one
alter table games add column lowest_wins boolean;
