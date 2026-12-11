package com.korv.sidequest

import kotlin.random.Random

enum class Category(val label: String, val symbol: String, val description: String) {
    RANDOM("Random shit", "✦", "Anything could happen."),
    FUN("Fun shit", "☺", "For the plot."),
    BULLSHIT("Bullshit", "?", "Unnecessarily unserious."),
    ADVENTURE("Adventure", "◇", "See familiar places differently."),
    GAMES("Mini games", "✣", "Tiny games for absolutely no reason."),
    CREATIVE("Creative shit", "✎", "Make something out of nothing.");
}
enum class Place(val label: String) { INDOOR("Indoors"), OUTDOOR("Outdoors"), ANY("Either") }
enum class Energy(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }
enum class Company(val label: String) { SOLO("Solo"), SOCIAL("With someone") }
enum class Mood(val label: String) { BORED("Bored"), LAZY("Low-key"), ENERGETIC("Energetic"), CREATIVE("Creative"), ADVENTUROUS("Curious") }
enum class Format(val label: String) { SINGLE("Single quest"), CHAIN("Quest chain"), CLASSIC("Original quests") }
enum class Supplies(val label: String) { NONE("No supplies"), OBJECTS("Everyday objects"), PAPER("Paper & pen"), PHONE("Phone") }
data class Quest(val id: String, val category: Category, val title: String, val description: String, val minutes: Int, val place: Place, val energy: Energy, val company: Company = Company.SOLO, val paid: Boolean = false, val custom: Boolean = false, val steps: List<String> = emptyList()) {
    val xp: Int get() = (10 + minutes * 2).coerceIn(15, 100)
}
data class Filters(val category: Category? = null, val place: Place? = null, val maxMinutes: Int? = null, val energy: Energy? = null, val company: Company? = null, val freeOnly: Boolean = true, val mood: Mood? = null, val format: Format? = null, val supplies: Supplies? = null)
object QuestEngine {
    fun eligible(quests: List<Quest>, f: Filters): List<Quest> = quests.filter { q ->
        (f.category == null || q.category == f.category) &&
        (f.place == null || f.place == Place.ANY || q.place == Place.ANY || q.place == f.place) &&
        (f.maxMinutes == null || q.minutes <= f.maxMinutes) &&
        (f.energy == null || q.energy == f.energy) &&
        (f.company == null || q.company == f.company) && (!f.freeOnly || !q.paid)
    }
    fun draw(quests: List<Quest>, f: Filters, recent: List<String>, current: String?, random: Random = Random.Default): Quest? {
        val pool = eligible(quests, f)
        if (pool.isEmpty()) return null
        val different = pool.filter { it.id != current }.ifEmpty { pool }
        val fresh = different.filter { it.id !in recent.take(12) }
        return fresh.ifEmpty { different }.random(random)
    }
    fun level(xp: Int) = 1 + xp.coerceAtLeast(0) / 100
    fun title(xp: Int) = when (level(xp)) { 1 -> "NPC with potential"; in 2..4 -> "Curious wanderer"; in 5..9 -> "Sidequest enthusiast"; in 10..19 -> "Plot twist specialist"; else -> "Optional objective legend" }
}
