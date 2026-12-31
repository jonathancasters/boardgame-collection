insert into mechanics (name_en, name_nl, explanation_en, explanation_nl)
select * from (values
    ('Tableau building', 'Tableau bouwen',
     'You lay out your own cards or buildings in front of you. Together they give you points or better turns.',
     'Je bouwt voor jezelf een rij kaarten of gebouwen op tafel. Samen leveren ze punten of betere beurten op.'),
    ('Auction and bidding', 'Bieden en veilen',
     'You bid against each other for what is on offer. Paying too much hurts as well.',
     'Je biedt tegen elkaar op voor wat er te koop is. Te veel betalen doet ook pijn.')
) as new (english, dutch, explanation_en, explanation_nl)
where not exists (select from mechanics where lower(name_en) = lower(english) or lower(name_nl) = lower(dutch));

insert into tags (name_en, name_nl) select 'Children', 'Kinderen'
where not exists (select from tags where lower(name_en) in ('children', 'kids') or lower(name_nl) in ('kinderen', 'kids'));
