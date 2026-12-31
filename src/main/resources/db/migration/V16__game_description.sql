alter table games add column description text check (description = btrim(description) and length(description) between 1 and 500);
