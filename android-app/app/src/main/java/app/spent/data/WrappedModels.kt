package app.spent.data

import kotlinx.serialization.Serializable

/** A person's year as the server worked it out (see src/lib/wrapped.ts). Money is in minor units. */
@Serializable
data class WrappedStoryResponse(val story: WrappedStory? = null)

@Serializable
data class WrappedStory(
    val year: Int = 2026,
    val firstName: String = "",
    val currency: String = "INR",
    val eligible: Boolean = false,
    val entries: Int = 0,
    val activeDays: Int = 0,
    val streak: WrappedStreak = WrappedStreak(),
    val heat: List<Int> = emptyList(),
    val spent: Long = 0,
    val income: Long = 0,
    val keptPercent: Int? = null,
    val perDay: Long = 0,
    val categories: List<WrappedCategory> = emptyList(),
    val place: WrappedPlace? = null,
    val months: List<Long> = emptyList(),
    val topMonth: WrappedMonth? = null,
    val noSpend: WrappedQuiet = WrappedQuiet(),
    val goals: WrappedGoals? = null,
    val personality: WrappedPersonality = WrappedPersonality(),
)

@Serializable data class WrappedStreak(val days: Int = 0, val from: String? = null)

@Serializable data class WrappedCategory(val name: String = "", val amount: Long = 0, val percent: Int = 0)

@Serializable data class WrappedPlace(val name: String = "", val visits: Int = 0, val spent: Long = 0, val biggest: Long = 0, val weekday: String = "", val perMonth: Int = 0)

@Serializable data class WrappedMonth(val index: Int = 0, val amount: Long = 0, val abovePercent: Int? = null)

@Serializable data class WrappedQuiet(val days: Int = 0, val weekday: String? = null)

@Serializable data class WrappedGoals(val done: Int = 0, val total: Int = 0, val saved: Long = 0, val list: List<WrappedGoal> = emptyList())

@Serializable data class WrappedGoal(val name: String = "", val percent: Int = 0, val completed: Boolean = false)

@Serializable data class WrappedPersonality(val title: String = "", val line: String = "", val traits: List<String> = emptyList())
