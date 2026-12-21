package com.joecode.fragrancevault.data

/** Alternative spellings mapped to the dataset's country names. */
private val aliases = mapOf(
    "usa" to "united states of america",
    "us" to "united states of america",
    "u.s.a." to "united states of america",
    "united states" to "united states of america",
    "america" to "united states of america",
    "uk" to "united kingdom",
    "u.k." to "united kingdom",
    "england" to "united kingdom",
    "great britain" to "united kingdom",
    "britain" to "united kingdom",
    "scotland" to "united kingdom",
    "uae" to "united arab emirates",
    "u.a.e." to "united arab emirates",
    "emirates" to "united arab emirates",
    "dubai" to "united arab emirates",
    "czech republic" to "czechia",
    "korea" to "south korea",
    "republic of korea" to "south korea",
    "holland" to "netherlands",
    "the netherlands" to "netherlands",
    "ivory coast" to "côte d'ivoire",
    "north macedonia" to "macedonia",
    "bosnia and herzegovina" to "bosnia and herz.",
    "dominican republic" to "dominican rep.",
    "türkiye" to "turkey",
    "turkiye" to "turkey",
    "russian federation" to "russia",
    "kingdom of saudi arabia" to "saudi arabia",
    "ksa" to "saudi arabia",
)

/** Lowercase country name as the bundled world map spells it, or null when blank. */
fun normalizeCountry(raw: String?): String? {
    val key = raw?.trim()?.lowercase()?.removePrefix("the ")?.takeIf { it.isNotEmpty() } ?: return null
    return aliases[key] ?: key
}
