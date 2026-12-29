-- Stays the same for as long as the game exists, because it is printed on paper
alter table games add column code text not null unique default substr(md5(gen_random_uuid()::text), 1, 8);
