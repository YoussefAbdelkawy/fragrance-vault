package com.joecode.fragrancevault.data

/** An achievement shown on the profile. [progress] and [goal] drive the progress bar of locked badges. */
data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val goal: Int,
) {
    val earned: Boolean get() = progress >= goal
    val fraction: Float get() = (progress.toFloat() / goal).coerceIn(0f, 1f)
}

/** Countries of origin across the shelf, in the bundled map's spelling, most common first. */
fun passportCountries(shelf: List<SavedFragrance>): List<Pair<String, Int>> =
    shelf.mapNotNull { normalizeCountry(it.fragrance.country) }
        .groupingBy { it }.eachCount()
        .toList()
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

/** Longest run of consecutive days with at least one wear logged. */
fun longestStreak(wears: List<Wear>): Int {
    val days = wears.map { it.date }.toSortedSet()
    var best = 0
    var run = 0
    var previous: java.time.LocalDate? = null
    for (day in days) {
        run = if (previous != null && previous.plusDays(1) == day) run + 1 else 1
        best = maxOf(best, run)
        previous = day
    }
    return best
}

fun computeBadges(shelf: List<SavedFragrance>, wears: List<Wear>): List<Badge> {
    val bottles = shelf.size
    val houses = shelf.map { it.fragrance.brand.trim().lowercase() }.filter { it.isNotEmpty() }.toSet().size
    val countries = passportCountries(shelf).size
    val seasonsCovered = shelf.mapNotNull { item ->
        item.fragrance.seasonRanking.filter { it.score > 0 }.maxByOrNull { it.score }?.let { seasonGroup(it.name) }
    }.toSet().size
    val compliments = wears.sumOf { it.compliments }
    val signature = wears.groupingBy { it.dedupeKey }.eachCount().values.maxOrNull() ?: 0

    return listOf(
        Badge("first_bottle", "First bottle", "Add a fragrance to your shelf", bottles, 1),
        Badge("collector", "Collector", "Own 10 fragrances", bottles, 10),
        Badge("connoisseur", "Connoisseur", "Own 25 fragrances", bottles, 25),
        Badge("curator", "Curator", "Own 50 fragrances", bottles, 50),
        Badge("house_explorer", "House explorer", "Own fragrances from 5 different houses", houses, 5),
        Badge("globetrotter", "Globetrotter", "Own fragrances from 5 countries", countries, 5),
        Badge("four_seasons", "Four seasons", "Have a fragrance for every season", seasonsCovered, 4),
        Badge("first_wear", "First spray", "Log your first wear", wears.size, 1),
        Badge("week_streak", "Week streak", "Log a wear 7 days in a row", longestStreak(wears), 7),
        Badge("signature", "Signature scent", "Wear the same fragrance 10 times", signature, 10),
        Badge("crowd_pleaser", "Crowd pleaser", "Collect 10 compliments", compliments, 10),
    )
}
