package com.joecode.fragrancevault.data

/*
 * Pure functions behind the badges and the stats page, kept free of Android
 * code so they can be unit tested.
 */

/** Two or more shared accords counts as "similar", as in the original app. */
const val SIMILAR_ACCORD_THRESHOLD = 2

/**
 * Finds an owned fragrance that shares enough accords with [candidate].
 * The candidate itself (same brand and name) never counts, so a fragrance
 * is not reported as similar to itself.
 */
fun findSimilarOwned(candidate: Fragrance, owned: List<Fragrance>): Fragrance? {
    val accords = candidate.mainAccords.map { it.lowercase() }.toSet()
    if (accords.size < SIMILAR_ACCORD_THRESHOLD) return null
    return owned.firstOrNull { other ->
        other.dedupeKey != candidate.dedupeKey &&
            other.mainAccords.count { it.lowercase() in accords } >= SIMILAR_ACCORD_THRESHOLD
    }
}

/** Longevity on a 1-5 scale. Accepts the catalogue's and the manual-add form's wording. */
fun longevityScore(value: String?): Double? = when (value?.trim()?.lowercase()) {
    "very weak", "poor" -> 1.0
    "weak" -> 1.5
    "moderate" -> 2.0
    "good", "long" -> 3.0
    "long lasting" -> 4.0
    "very long lasting", "eternal" -> 5.0
    else -> null
}

fun longevityLabel(score: Double): String = when {
    score >= 4.5 -> "Eternal"
    score >= 3.5 -> "Long lasting"
    score >= 2.5 -> "Good"
    score >= 1.5 -> "Moderate"
    else -> "Poor"
}

/** Sillage on a 1-4 scale. */
fun sillageScore(value: String?): Double? = when (value?.trim()?.lowercase()) {
    "intimate" -> 1.0
    "soft" -> 1.5
    "moderate" -> 2.0
    "strong" -> 3.0
    "enormous" -> 4.0
    else -> null
}

fun sillageLabel(score: Double): String = when {
    score >= 3.5 -> "Enormous"
    score >= 2.5 -> "Strong"
    score >= 1.5 -> "Moderate"
    else -> "Intimate"
}

/** Normalises gender wording ("for men", "Male", "unisex") to one of three values. */
fun genderGroup(value: String?): String? {
    val v = value?.lowercase() ?: return null
    return when {
        "unisex" in v || ("women" in v && "men" in v.replace("women", "")) -> "Unisex"
        "female" in v || "women" in v || "woman" in v -> "Female"
        "male" in v || "men" in v || "man" in v -> "Male"
        else -> null
    }
}

val SEASONS = listOf("Spring", "Summer", "Fall", "Winter")

/** Maps the catalogue's season names (which include "autumn") onto [SEASONS]. */
fun seasonGroup(name: String): String? = when (name.trim().lowercase()) {
    "spring" -> "Spring"
    "summer" -> "Summer"
    "fall", "autumn" -> "Fall"
    "winter" -> "Winter"
    else -> null
}

data class CollectionStats(
    val total: Int,
    val totalValue: Double,
    val byType: Map<BottleType, Int>,
    val topAccords: List<Pair<String, Int>>,
    val topHouses: List<Pair<String, Int>>,
    val houseCount: Int,
    val averageLongevity: String?,
    val averageSillage: String?,
    val genders: List<Pair<String, Int>>,
    val concentrations: List<Pair<String, Int>>,
    val seasons: List<Pair<String, Double>>,
) {
    val dominantSeason: String? get() = seasons.filter { it.second > 0 }.maxByOrNull { it.second }?.first
}

fun computeStats(items: List<SavedFragrance>): CollectionStats {
    val fragrances = items.map { it.fragrance }
    fun <K> List<K>.ranked(): List<Pair<K, Int>> =
        groupingBy { it }.eachCount().toList().sortedByDescending { it.second }

    val longevity = fragrances.mapNotNull { longevityScore(it.longevity) }
    val sillage = fragrances.mapNotNull { sillageScore(it.sillage) }

    val seasonTotals = SEASONS.associateWith { 0.0 }.toMutableMap()
    fragrances.flatMap { it.seasonRanking }.forEach { ranked ->
        seasonGroup(ranked.name)?.let { seasonTotals[it] = seasonTotals.getValue(it) + ranked.score }
    }

    val houses = fragrances.map { it.brand.trim() }.filter { it.isNotEmpty() }
    return CollectionStats(
        total = items.size,
        totalValue = fragrances.sumOf { it.price ?: 0.0 },
        byType = BottleType.entries.associateWith { type -> items.count { it.type == type } },
        topAccords = fragrances.flatMap { f -> f.mainAccords.map { it.trim().lowercase() } }.ranked().take(5),
        topHouses = houses.ranked().take(5),
        houseCount = houses.toSet().size,
        averageLongevity = longevity.takeIf { it.isNotEmpty() }?.let { longevityLabel(it.average()) },
        averageSillage = sillage.takeIf { it.isNotEmpty() }?.let { sillageLabel(it.average()) },
        genders = fragrances.mapNotNull { genderGroup(it.gender) }.ranked(),
        concentrations = fragrances.mapNotNull { it.oilType?.trim()?.uppercase()?.ifEmpty { null } }.ranked(),
        seasons = SEASONS.map { it to seasonTotals.getValue(it) },
    )
}
