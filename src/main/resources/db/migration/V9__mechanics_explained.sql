alter table mechanics
    add column explanation_en text check (length(explanation_en) between 1 and 300),
    add column explanation_nl text check (length(explanation_nl) between 1 and 300);

update mechanics set explanation_en = texts.english, explanation_nl = texts.dutch from (values
    ('Worker placement', 'You take turns placing a pawn on an action. A spot that is taken is closed to everyone else.', 'Om de beurt zet je een pion op een actie. Een plek die bezet is, kan niemand anders nog kiezen.'),
    ('Engine building', 'You start small and build a machine: what you collect earns you more and more.', 'Je begint klein en bouwt een motor: wat je verzamelt, levert je steeds meer op.'),
    ('Deck building', 'Everyone starts with the same weak cards and adds better ones during the game.', 'Iedereen begint met dezelfde zwakke kaarten en krijgt er tijdens het spel betere bij.'),
    ('Tile placement', 'You lay tiles next to each other to make a board, a landscape or a pattern.', 'Je legt tegels aan elkaar tot een bord, een landschap of een patroon.'),
    ('Area control', 'You try to hold the most or the best places on the board, often at the expense of others.', 'Je probeert de meeste of de beste plekken op het bord in handen te krijgen, vaak ten koste van de anderen.'),
    ('Drafting', 'You pick one card or tile from a shared offer. What you leave is for the others.', 'Je kiest één kaart of tegel uit een gedeeld aanbod. Wat je laat liggen, is voor de anderen.'),
    ('Dice', 'You roll dice and make the best of what you get.', 'Je gooit dobbelstenen en maakt er het beste van.'),
    ('Trick-taking and card play', 'Everyone plays a card and the best one wins the trick, as in whist.', 'Iedereen speelt een kaart en de beste wint de slag, zoals bij wiezen.'),
    ('Cooperative', 'You play together against the game. Everyone wins, or everyone loses.', 'Je speelt samen tegen het spel. Iedereen wint, of iedereen verliest.'),
    ('Social deduction', 'Someone is lying about who they are. Find out who, or make sure nobody finds you.', 'Iemand liegt over wie hij is. Zoek uit wie, of zorg dat niemand jou ontmaskert.'),
    ('Other', 'Fits in none of the other boxes.', 'Past in geen enkel ander vakje.')
) as texts (name, english, dutch) where mechanics.name_en = texts.name;
