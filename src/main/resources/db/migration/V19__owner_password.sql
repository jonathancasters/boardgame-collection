-- Only for the owner, to notice a new password
alter table people add column password_hash text;
