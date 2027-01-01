-- On how many days of a month somebody came by. Only the last of those days is known, to count each day once.
create table visits (
    person_id bigint not null references people on delete cascade,
    month     date   not null check (extract(day from month) = 1),
    days      int    not null check (days between 1 and 31),
    last_on   date   not null,
    primary key (person_id, month)
);
