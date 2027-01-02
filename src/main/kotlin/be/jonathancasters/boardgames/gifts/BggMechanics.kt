package be.jonathancasters.boardgames.gifts

/** The codes of our mechanics, each with what it is called on BoardGameGeek. */
private val namesOnBgg = mapOf(
    "WORKER_PLACEMENT" to setOf("Worker Placement", "Worker Placement with Dice Workers", "Worker Placement, Different Worker Types"),
    "DECK_BUILDING" to setOf("Deck, Bag, and Pool Building", "Deck Construction"),
    "TILE_PLACEMENT" to setOf("Tile Placement", "Pattern Building", "Grid Coverage"),
    "AREA_CONTROL" to setOf("Area Majority / Influence"),
    "DRAFTING" to setOf("Open Drafting", "Closed Drafting"),
    "ROUTES" to setOf("Network and Route Building", "Connections", "Pick-up and Deliver"),
    "SETS" to setOf("Set Collection"),
    "AUCTIONS" to setOf("Auction / Bidding", "Auction Compensation", "Closed Economy Auction", "Constrained Bidding", "Negotiation", "Trading"),
    "DICE" to setOf("Dice Rolling", "Push Your Luck", "Re-rolling and Locking"),
    "TRICK_TAKING" to setOf("Trick-taking", "Ladder Climbing"),
    "BLUFFING" to setOf("Hidden Roles", "Traitor Game", "Betting and Bluffing", "Roles with Asymmetric Information"),
    "DEDUCTION" to setOf("Deduction", "Targeted Clues", "Induction", "Questions and Answers"),
    "DEXTERITY" to setOf("Flicking", "Stacking and Balancing"),
    "ADVENTURE" to setOf("Narrative Choice / Paragraph", "Role Playing"),
    "COOPERATIVE" to setOf("Cooperative Game"),
)

/** BoardGameGeek has no name for engine building, and many names for kinds of auctions. */
fun ourMechanics(onBgg: List<String>): Set<String> =
    namesOnBgg.filterValues { names -> onBgg.any { it in names } }.keys +
        if (onBgg.any { it.startsWith("Auction:") }) setOf("AUCTIONS") else emptySet()
