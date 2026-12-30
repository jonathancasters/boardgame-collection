-- Easy, normal, challenging and hard, instead of easy, normal, hard and extreme
alter table ratings drop constraint ratings_felt_weight_check;
update ratings set felt_complexity = case felt_complexity when 'HARD' then 'CHALLENGING' when 'EXTREME' then 'HARD' else felt_complexity end;
alter table ratings add constraint ratings_felt_complexity check (felt_complexity in ('EASY', 'NORMAL', 'CHALLENGING', 'HARD'));
