package com.joecode.fragrancevault.data

/**
 * A fragrance as stored in the catalogue (`fragrances`) and copied into a
 * user's shelf or wishlist. Firestore documents were written by hand-built
 * maps in the original app, so every field is optional and parsed leniently.
 */
data class Fragrance(
    val id: String = "",
    val name: String = "",
    val brand: String = "",
    val imageUrl: String? = null,
    val gender: String? = null,
    val oilType: String? = null,
    val longevity: String? = null,
    val sillage: String? = null,
    val price: Double? = null,
    val year: String? = null,
    val country: String? = null,
    val perfumers: String? = null,
    val mainAccords: List<String> = emptyList(),
    val notes: NotePyramid = NotePyramid(),
    val seasonRanking: List<RankedValue> = emptyList(),
    val blindBuyScore: Double? = null,
) {
    /** Key used to spot duplicates on the shelf, matching the original app. */
    val dedupeKey: String get() = "${brand}_$name".lowercase()
}

data class NotePyramid(
    val top: List<String> = emptyList(),
    val middle: List<String> = emptyList(),
    val base: List<String> = emptyList(),
) {
    val all: List<String> get() = top + middle + base
    val isEmpty: Boolean get() = top.isEmpty() && middle.isEmpty() && base.isEmpty()
}

data class RankedValue(val name: String, val score: Double)

enum class BottleType(val key: String, val label: String) {
    FullBottle("full_bottle", "Full bottle"),
    Sample("sample", "Sample"),
    Decant("decant", "Decant");

    companion object {
        fun from(key: String?): BottleType = entries.firstOrNull { it.key == key } ?: FullBottle
    }
}

enum class Priority(val key: String, val label: String) {
    High("high", "High"),
    Medium("medium", "Medium"),
    Low("low", "Low");

    companion object {
        fun from(key: String?): Priority = entries.firstOrNull { it.key == key } ?: Medium
    }
}

/** A fragrance saved under users/{uid}/collection or users/{uid}/wishlist. */
data class SavedFragrance(
    val docId: String,
    val fragrance: Fragrance,
    val type: BottleType,
    val addedAt: Long,
    val priority: Priority = Priority.Medium,
    val personalNote: String? = null,
)

/** A user submission waiting in `fragrances_pending`. */
data class PendingSubmission(
    val docId: String,
    val fragrance: Fragrance,
    val submittedBy: String?,
    val submittedAt: Long?,
)

data class AdminEntry(
    val uid: String,
    val email: String?,
    val superAdmin: Boolean,
)
