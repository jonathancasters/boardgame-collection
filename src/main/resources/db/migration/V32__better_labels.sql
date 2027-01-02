-- So the app knows a label after the owner gave it another name
alter table mechanics add column code text unique;
alter table tags
    add column explanation_en text check (length(explanation_en) between 1 and 300),
    add column explanation_nl text check (length(explanation_nl) between 1 and 300);

-- These came with V2, in this order
update mechanics set code = first.code from (values
    (1, 'WORKER_PLACEMENT'), (2, 'ENGINE_BUILDING'), (3, 'DECK_BUILDING'), (4, 'TILE_PLACEMENT'), (5, 'AREA_CONTROL'), (6, 'DRAFTING'),
    (7, 'DICE'), (8, 'TRICK_TAKING'), (9, 'COOPERATIVE'), (10, 'BLUFFING'), (11, 'OTHER')
) as first (id, code) where mechanics.id = first.id;
update mechanics set code = 'AUCTIONS' where id = (
    select min(id) from mechanics where code is null and (name_en = 'Auction and bidding' or explanation_en = 'You bid against each other for what is on offer. Paying too much hurts as well.')
);

-- What the owner changed stays as it is
update mechanics m set name_en = new.english, name_nl = new.dutch from (values
    ('DICE', 'Dice', 'Dobbelstenen', 'Dice and luck', 'Dobbelen en gokken'),
    ('BLUFFING', 'Social deduction', 'Bluffen en ontmaskeren', 'Bluffing and hidden roles', 'Bluffen en ontmaskeren'),
    ('AUCTIONS', 'Auction and bidding', 'Bieden en veilen', 'Auctions and trading', 'Bieden en handelen')
) as new (code, old_english, old_dutch, english, dutch)
where m.code = new.code and m.name_en = old_english and m.name_nl = old_dutch
    and not exists (select from mechanics o where o.id <> m.id and (lower(o.name_en) = lower(english) or lower(o.name_nl) = lower(dutch)));

update mechanics m set explanation_en = new.english, explanation_nl = new.dutch from (values
    ('ENGINE_BUILDING',
     'You start small and build a machine: what you collect earns you more and more.', 'Je begint klein en bouwt een motor: wat je verzamelt, levert je steeds meer op.',
     'You start small and build a machine: what you collect or lay out in front of you earns you more and more.', 'Je begint klein en bouwt een motor: wat je verzamelt of voor je uitlegt, levert je steeds meer op.'),
    ('DICE',
     'You roll dice and make the best of what you get.', 'Je gooit dobbelstenen en maakt er het beste van.',
     'You roll or draw and make the best of it, or dare to go on.', 'Je gooit of trekt en maakt er het beste van, of durft nog verder te gaan.'),
    ('TRICK_TAKING',
     'Everyone plays a card and the best one wins the trick, as in whist.', 'Iedereen speelt een kaart en de beste wint de slag, zoals bij wiezen.',
     'Everyone plays a card and the best one takes the trick, or you try to get rid of your cards first.', 'Iedereen legt een kaart en de beste haalt de slag, of je probeert als eerste je kaarten kwijt te raken.'),
    ('BLUFFING',
     'Someone is lying about who they are. Find out who, or make sure nobody finds you.', 'Iemand liegt over wie hij is. Zoek uit wie, of zorg dat niemand jou ontmaskert.',
     'Somebody is lying. Find out who, or keep a straight face.', 'Iemand liegt. Zoek uit wie, of hou je gezicht in de plooi.'),
    ('AUCTIONS',
     'You bid against each other for what is on offer. Paying too much hurts as well.', 'Je biedt tegen elkaar op voor wat er te koop is. Te veel betalen doet ook pijn.',
     'You bid, swap and haggle, and hope you didn’t pay too much.', 'Je biedt, ruilt en onderhandelt, en hoopt dat je niet te veel betaalde.')
) as new (code, old_english, old_dutch, english, dutch)
where m.code = new.code and m.explanation_en = old_english and m.explanation_nl = old_dutch;

create temporary table new_labels (kind text, code text, english text, dutch text, explanation_en text, explanation_nl text) on commit drop;
insert into new_labels values
    ('mechanic', 'ROUTES', 'Route building', 'Routes bouwen', 'You link places on the map before someone blocks your way.', 'Je verbindt plekken op de kaart voor iemand je de weg afsnijdt.'),
    ('mechanic', 'SETS', 'Set collection', 'Setjes verzamelen', 'You collect things that belong together, and a full set pays best.', 'Je verzamelt wat bij elkaar hoort, en een volledig setje brengt het meest op.'),
    ('mechanic', 'DEDUCTION', 'Clues and deduction', 'Raden en speuren', 'You give or gather clues until someone works it out.', 'Je geeft of zoekt hints tot iemand het doorheeft.'),
    ('mechanic', 'DEXTERITY', 'Dexterity', 'Behendigheid', 'You stack, flick or balance, so a steady hand helps.', 'Je stapelt, schiet of balanceert, dus een vaste hand helpt.'),
    ('mechanic', 'ADVENTURE', 'Adventure and story', 'Avontuur en verhaal', 'You play a hero, explore and fight, and see how the story goes on.', 'Je speelt een held, gaat op verkenning en vecht, en ziet hoe het verhaal verdergaat.'),
    ('tag', null, 'Beginners', 'Beginners', 'You can explain it in five minutes to someone who never plays.', 'Je legt het op vijf minuten uit aan iemand die nooit speelt.'),
    ('tag', null, 'Family', 'Familie', 'Fun for kids from about 8 and grandparents at the same table.', 'Leuk voor kinderen vanaf een jaar of 8 én de grootouders aan dezelfde tafel.'),
    ('tag', null, 'Small children', 'Kleine kinderen', 'Works from about 4 or 5, without reading.', 'Lukt vanaf een jaar of 4 à 5, zonder te lezen.'),
    ('tag', null, 'Party', 'Feestje', 'Loud, quick, and nobody minds if you walk off for a drink.', 'Luid, snel, en niemand vindt het erg als je even iets gaat drinken.'),
    ('tag', null, 'Just the two of us', 'Met twee', 'Really good with two, not just possible.', 'Echt goed met twee, niet gewoon mogelijk.'),
    ('tag', null, 'A calm evening', 'Een rustige avond', 'Nobody wrecks what you built.', 'Niemand maakt kapot wat jij gebouwd hebt.'),
    ('tag', null, 'A campaign', 'Een campagne', 'You play several evenings in a row with the same people.', 'Je speelt meerdere avonden na elkaar met dezelfde mensen.');

-- One that the owner added already is the same one
update mechanics m set code = new.code, explanation_en = coalesce(m.explanation_en, case when m.explanation_nl is null then new.explanation_en end), explanation_nl = coalesce(m.explanation_nl, case when m.explanation_en is null then new.explanation_nl end)
from new_labels new where new.kind = 'mechanic' and m.id = (select min(id) from mechanics o where o.code is null and (lower(o.name_en) = lower(english) or lower(o.name_nl) = lower(dutch)));
insert into mechanics (code, name_en, name_nl, explanation_en, explanation_nl)
select code, english, dutch, explanation_en, explanation_nl from new_labels where kind = 'mechanic'
    and not exists (select from mechanics m where m.code = new_labels.code or lower(name_en) = lower(english) or lower(name_nl) = lower(dutch));

update tags t set name_en = new.english, name_nl = new.dutch from (values
    ('Two players', 'Twee spelers', 'Just the two of us', 'Met twee'),
    ('Children', 'Kinderen', 'Small children', 'Kleine kinderen')
) as new (old_english, old_dutch, english, dutch)
where name_en = old_english and name_nl = old_dutch
    and not exists (select from tags o where o.id <> t.id and (lower(o.name_en) = lower(english) or lower(o.name_nl) = lower(dutch)));
-- The others were there before, so one that is missing was renamed or deleted by the owner
insert into tags (name_en, name_nl) select english, dutch from new_labels where kind = 'tag' and english in ('A calm evening', 'A campaign')
    and not exists (select from tags where lower(name_en) = lower(english) or lower(name_nl) = lower(dutch));
update tags t set explanation_en = new.explanation_en, explanation_nl = new.explanation_nl
from new_labels new where new.kind = 'tag' and t.name_en = english and t.name_nl = dutch;

-- Not worth a place in the list while no game has them. Tableau building is now a part of engine building.
delete from tags where (name_en, name_nl) in (('Experts', 'Experts'), ('Big group', 'Grote groep')) and not exists (select from game_tags where tag_id = tags.id);
delete from mechanics m where (name_en, name_nl) = ('Tableau building', 'Tableau bouwen')
    and explanation_en = 'You lay out your own cards or buildings in front of you. Together they give you points or better turns.'
    and explanation_nl = 'Je bouwt voor jezelf een rij kaarten of gebouwen op tafel. Samen leveren ze punten of betere beurten op.'
    and not exists (select from games where mechanic_id = m.id) and not exists (select from game_extra_mechanics where mechanic_id = m.id);
