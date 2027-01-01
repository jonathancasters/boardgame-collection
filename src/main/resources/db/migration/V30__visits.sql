-- On how many days of a month somebody came by. The last of those days is only known in this month, to count each day once.
create table visits (
    person_id bigint not null references people on delete cascade,
    month     date   not null check (extract(day from month) = 1),
    days      int    not null check (days between 1 and 31),
    last_on   date,
    primary key (person_id, month)
);

-- Or everybody who was here before this update would look absent
insert into visits (person_id, month, days, last_on)
select person_id, date_trunc('month', last_day)::date, 1, last_day
from (select person_id, max(last_seen_at at time zone 'Europe/Brussels')::date as last_day from sessions group by person_id) seen;
