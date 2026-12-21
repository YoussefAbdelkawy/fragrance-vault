package com.joecode.fragrancevault.data

/** Text match across name, house, perfumer, accords and notes. */
fun Fragrance.matches(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    return name.lowercase().contains(q) ||
        brand.lowercase().contains(q) ||
        perfumers.orEmpty().lowercase().contains(q) ||
        mainAccords.any { it.lowercase().contains(q) } ||
        notes.all.any { it.lowercase().contains(q) }
}

/** Orders results so name and house matches come before note and accord matches. */
fun List<Fragrance>.search(query: String): List<Fragrance> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return this
    return filter { it.matches(q) }.sortedBy {
        when {
            it.name.lowercase().startsWith(q) -> 0
            it.name.lowercase().contains(q) -> 1
            it.brand.lowercase().contains(q) -> 2
            else -> 3
        }
    }
}
