package com.joecode.fragrancevault.data

import com.google.firebase.Timestamp

/*
 * Conversion between Firestore maps and the app's models.
 *
 * The catalogue was imported from the Fragella API and later extended by
 * manual submissions, so the same field can arrive in several shapes
 * (number or string years, a list or a string of perfumers, notes as
 * objects or plain strings). Everything here tolerates those differences.
 */

internal fun Map<String, Any?>.toFragrance(id: String): Fragrance = Fragrance(
    id = id,
    name = string("name").orEmpty(),
    brand = string("brand").orEmpty(),
    imageUrl = string("imageUrl")?.takeIf { it.isNotBlank() },
    gender = string("gender"),
    oilType = string("oilType"),
    longevity = string("longevity"),
    sillage = string("sillage"),
    price = number("price"),
    year = string("year"),
    country = string("country")?.trim()?.takeIf { it.isNotEmpty() },
    perfumers = when (val p = this["perfumers"]) {
        is List<*> -> p.mapNotNull { it?.toString() }.joinToString(", ").ifBlank { null }
        null -> null
        else -> p.toString().ifBlank { null }
    },
    mainAccords = stringList(this["mainAccords"]),
    notes = notePyramid(this["notes"]),
    seasonRanking = rankedList(this["seasonRanking"]),
    blindBuyScore = number("blindBuyScore"),
)

/** Writes a fragrance back in the same shape the original app used. */
internal fun Fragrance.toMap(): Map<String, Any?> = buildMap {
    put("name", name)
    put("brand", brand)
    imageUrl?.let { put("imageUrl", it) }
    gender?.let { put("gender", it) }
    oilType?.let { put("oilType", it) }
    longevity?.let { put("longevity", it) }
    sillage?.let { put("sillage", it) }
    price?.let { put("price", it) }
    year?.let { put("year", it) }
    country?.let { put("country", it) }
    perfumers?.let { put("perfumers", it) }
    put("mainAccords", mainAccords)
    put(
        "notes",
        mapOf(
            "Top" to notes.top.map { mapOf("name" to it) },
            "Middle" to notes.middle.map { mapOf("name" to it) },
            "Base" to notes.base.map { mapOf("name" to it) },
        ),
    )
    if (seasonRanking.isNotEmpty()) {
        put("seasonRanking", seasonRanking.map { mapOf("name" to it.name, "score" to it.score) })
    }
    blindBuyScore?.let { put("blindBuyScore", it) }
}

internal fun Map<String, Any?>.toSaved(docId: String): SavedFragrance = SavedFragrance(
    docId = docId,
    fragrance = toFragrance(docId),
    type = BottleType.from(string("type")),
    addedAt = millis("addedAt") ?: 0L,
    priority = Priority.from(string("priority")),
    // The original app stored the personal note in "notes", which clashes with
    // the note pyramid. New writes use "personalNote"; old string values are still read.
    personalNote = string("personalNote") ?: (this["notes"] as? String),
)

internal fun Map<String, Any?>.string(key: String): String? = when (val v = this[key]) {
    null -> null
    is String -> v
    is Number -> if (v.toDouble() % 1.0 == 0.0) v.toLong().toString() else v.toString()
    else -> v.toString()
}

internal fun Map<String, Any?>.number(key: String): Double? = when (val v = this[key]) {
    is Number -> v.toDouble()
    is String -> v.trim().removePrefix("$").toDoubleOrNull()
    else -> null
}

internal fun Map<String, Any?>.millis(key: String): Long? = when (val v = this[key]) {
    is Number -> v.toLong()
    is Timestamp -> v.toDate().time
    else -> null
}

private fun stringList(value: Any?): List<String> = when (value) {
    is List<*> -> value.mapNotNull { item ->
        when (item) {
            is String -> item
            is Map<*, *> -> item["name"]?.toString()
            else -> item?.toString()
        }?.trim()?.takeIf { it.isNotEmpty() }
    }
    is String -> value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    else -> emptyList()
}

private fun notePyramid(value: Any?): NotePyramid {
    val map = value as? Map<*, *> ?: return NotePyramid()
    fun layer(vararg keys: String): List<String> =
        keys.firstNotNullOfOrNull { k -> map.entries.firstOrNull { it.key.toString().equals(k, true) }?.value }
            .let(::stringList)
    return NotePyramid(
        top = layer("Top"),
        middle = layer("Middle", "Heart"),
        base = layer("Base"),
    )
}

private fun rankedList(value: Any?): List<RankedValue> = (value as? List<*>).orEmpty().mapNotNull { item ->
    val m = item as? Map<*, *> ?: return@mapNotNull null
    val name = m["name"]?.toString() ?: return@mapNotNull null
    val score = (m["score"] as? Number)?.toDouble() ?: 0.0
    RankedValue(name, score)
}
