alter table ratings add column felt_weight text check (felt_weight in ('EASY', 'NORMAL', 'HARD', 'EXTREME'));

insert into tags (name_en, name_nl) select 'Experts', 'Experts'
where not exists (select from tags where lower(name_en) in ('expert', 'experts') or lower(name_nl) in ('expert', 'experts'));

create table play_photos (
    play_id  bigint primary key references plays on delete cascade,
    image    bytea       not null,
    added_at timestamptz not null
);

alter table people add column tour_answered boolean not null default false;
