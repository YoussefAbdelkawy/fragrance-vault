package com.joecode.fragrancevault.data

private val LONGEVITY = mapOf(
    "very weak" to 1.0, "weak" to 3.0, "moderate" to 5.5, "long lasting" to 8.0, "very long lasting" to 10.0,
)
private val SILLAGE = mapOf(
    "intimate" to 2.0, "soft" to 3.5, "moderate" to 6.0, "strong" to 8.5, "enormous" to 10.0,
)

/**
 * The Vault score, 0 to 10: half the blind-buy score, a quarter longevity and a
 * quarter sillage. Missing parts are left out and the rest re-weighted, and
 * null is returned when there is nothing to score.
 */
fun vaultScore(f: Fragrance): Double? {
    val parts = listOfNotNull(
        f.blindBuyScore?.coerceIn(0.0, 10.0)?.let { it to 0.5 },
        f.longevity?.lowercase()?.trim()?.let(LONGEVITY::get)?.let { it to 0.25 },
        f.sillage?.lowercase()?.trim()?.let(SILLAGE::get)?.let { it to 0.25 },
    )
    if (parts.isEmpty()) return null
    val weight = parts.sumOf { it.second }
    return Math.round(parts.sumOf { it.first * it.second } / weight * 10) / 10.0
}

/** A short word for a score, shown under the gauge. */
fun scoreLabel(score: Double): String = when {
    score >= 8.5 -> "Exceptional"
    score >= 7.0 -> "Great"
    score >= 5.5 -> "Good"
    score >= 4.0 -> "Fair"
    else -> "Niche taste"
}
