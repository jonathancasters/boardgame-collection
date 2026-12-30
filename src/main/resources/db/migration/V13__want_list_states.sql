alter table wishes drop constraint wishes_stage_check;
update wishes set stage = 'TO_BUY' where stage = 'WANTED';
alter table wishes add constraint wishes_stage check (stage in ('TO_LOOK_INTO', 'TO_BUY', 'ON_ITS_WAY'));

-- Kickstarter does not tell when a campaign ends, so the owner can
alter table wishes add column campaign_ends date;

-- The whole address, now that a campaign can be on more than one site
update wishes set campaign = 'https://gamefound.com/projects/' || campaign;
update campaigns set path = 'https://gamefound.com/projects/' || path;
alter table campaigns rename column path to address;
