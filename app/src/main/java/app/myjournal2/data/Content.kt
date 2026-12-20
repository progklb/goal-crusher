package app.myjournal2.data

object Content {
    val prompts = listOf(
        "What made today feel good?",
        "What is one thing you want to remember about today?",
        "What drained your energy, and what gave it back?",
        "What did you finish today, big or small?",
        "What would make tomorrow easier?",
        "Who or what are you thankful for right now?",
        "What is on your mind that you want to set down here?",
    )
    val moods = listOf("Rough", "Low", "Okay", "Good", "Great")
    val defaultReset = listOf(
        "Look back at last week",
        "Clear and sort my inbox",
        "Check the calendar for the week ahead",
        "Pick my top 3 for the week",
        "Migrate unfinished tasks",
        "Tidy my desk or space",
        "Meal plan and shopping list",
        "Set one small self-care plan",
    )
    val listIdeas = listOf(
        "Books to read", "Unfinished projects", "Things that make me happy",
        "Gift ideas", "Places to visit", "Brain dump",
    )
    val lifeAreas = listOf("Health", "Relationships", "Work", "Money", "Home", "Fun", "Growth", "Rest")
    fun promptFor(dayOfMonth: Int) = prompts[dayOfMonth % prompts.size]
}
