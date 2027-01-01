-- Who is removed leaves with everything they said. Only a game that they still have at home holds them back.
alter table invites drop constraint invites_person_id_fkey, add foreign key (person_id) references people on delete cascade;
alter table sessions drop constraint sessions_person_id_fkey, add foreign key (person_id) references people on delete cascade;
alter table ratings drop constraint ratings_person_id_fkey, add foreign key (person_id) references people on delete cascade;
alter table play_players drop constraint play_players_person_id_fkey, add foreign key (person_id) references people on delete cascade;
alter table play_interest drop constraint play_interest_person_id_fkey, add foreign key (person_id) references people on delete cascade;
alter table night_guests drop constraint night_guests_person_id_fkey, add foreign key (person_id) references people on delete cascade;
alter table night_votes drop constraint night_votes_person_id_fkey, add foreign key (person_id) references people on delete cascade;

-- Without players, a play counts for the owner. That is not true when its only player was removed.
alter table plays add column was_without_owner boolean not null default false;
