package app.myjournal2.data

object Keepsakes {
    /** Starting prompts for Then & Again; a new year copies the year before's instead, once there is one. */
    val thenPrompts = listOf(
        "A goal I'm working on",
        "Savings total",
        "Recently watched",
        "A song I've been enjoying",
        "Something I've read",
        "An idea I have",
        "A food I've been enjoying",
        "A drink I've been enjoying",
        "Something I'm hoping for",
        "A current life problem",
        "Something I recently tried",
        "Something I'm curious about",
        "Something I'm wishing for",
        "A phrase I keep saying",
        "Something I'm nervous about",
    )

    val letterPrompts = listOf(
        "How the year just gone felt",
        "What I'm proud of",
        "What I'm hoping for in the year ahead",
        "Goals I hope I've reached by the time you read this",
        "Some encouragement for future me",
    )

    const val QUESTS = 52
    val questCategories = listOf("Trying something new", "Adventures", "Participating", "Experiencing", "Celebrating", "Making", "Hosting", "Bonus")

    /** Ideas to get going, by category. Saved only when tapped. */
    val questIdeas = mapOf(
        "Trying something new" to listOf("Try a new ice cream flavour", "Listen to a new band", "Try a new drink order", "Cook a dish from a new cuisine", "Read a genre I never pick"),
        "Adventures" to listOf("Go to a market", "Go somewhere new", "Try a new restaurant", "Take a day trip by train", "Watch a sunrise"),
        "Participating" to listOf("Do an escape room", "Take a class or workshop", "Join a local interest group", "Go to a quiz night", "Volunteer for a day"),
        "Experiencing" to listOf("See a stage performance", "Go to a live gig", "Visit a museum I've never been to", "Go stargazing", "See a film on my own"),
        "Celebrating" to listOf("Celebrate a birthday properly", "Have a favourite-things day", "Have a go-with-the-flow day", "Mark a small win with a treat"),
        "Making" to listOf("Make cookies from scratch", "Crochet something", "Make a drink syrup", "Bake bread", "Make a photo book"),
        "Hosting" to listOf("Host a themed dinner", "Host a potluck", "Host a craft afternoon", "Host a games night", "Host a film night"),
        "Bonus" to listOf("Go on a reading retreat", "Do a digital detox day", "Write a letter to an old friend"),
    )
    const val FIRST_QUEST = "Write a letter to future me"
    const val LAST_QUEST = "Write next year's side quest list"

    /**
     * Kev asked for Jess's (JashiiCorrin) "52 Side Quests for 2027" as a starting list to tweak.
     * Inserted once, only into an empty 2027 list (see JournalViewModel.seedQuests).
     */
    val quests2027: List<Pair<String, String>> = buildList {
        add("Write a letter to future me" to "Bonus")
        fun cat(c: String, vararg q: String) = q.forEach { add(it to c) }
        cat("Trying something new", "Eat a new ice cream flavour", "Listen to a new band", "Try a new drink order", "Eat a new snack",
            "Try tinting my eyebrows", "Wear a new-to-me clothing item that isn't black", "Support a new-to-me small stationery business")
        cat("Adventures", "Go on a reading retreat getaway", "Go to a market", "Go on a holiday", "Go on a friends' trip",
            "Go to a new restaurant", "Go to a convention or show", "Go somewhere new")
        cat("Participating", "Join a local interest group", "Do an escape room", "Run a D&D one-shot", "Try a solo journaling RPG",
            "Take a class or workshop", "Join a monthly reading challenge", "Do a creative collaboration")
        cat("Celebrating", "Celebrate Valentine's Day", "Celebrate my partner's birthday", "Celebrate Christmas in July", "Celebrate our anniversary",
            "Celebrate my birthday", "Celebrate Christmas", "Celebrate New Year's Eve")
        cat("Making", "Crochet something", "Make 7 new list book pages", "Bake cookies", "Make confit garlic",
            "Make a drink syrup", "Make sous vide chicken", "Make a giveaway journal")
        cat("Hosting", "Host a tea party", "Host a themed dinner party", "Host an eat-the-film night", "Host a crafty event",
            "Host a potluck", "Host a bring-a-friend event", "Host a make-and-share swap party")
        cat("Experiencing", "See a stage performance", "Go to a degustation (4+ courses)", "Attend a murder mystery party", "Have a favourite-things day",
            "Have a go-with-the-flow day", "Try electrolysis", "Have a proper staycation")
        cat("Bonus", "Find my tarot card of the year", "Write my side quest list for 2028")
    }
}
