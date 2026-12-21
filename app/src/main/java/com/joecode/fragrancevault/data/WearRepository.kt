package com.joecode.fragrancevault.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One day a fragrance was worn, stored under users/{uid}/wears. */
data class Wear(
    val id: String,
    val shelfDocId: String?,
    val name: String,
    val brand: String,
    val imageUrl: String?,
    val wornAt: Long,
    val compliments: Int,
    val note: String?,
) {
    val date: LocalDate get() = Instant.ofEpochMilli(wornAt).atZone(ZoneId.systemDefault()).toLocalDate()
    val dedupeKey: String get() = "${brand}_$name".lowercase()
}

class WearRepository(private val db: FirebaseFirestore) {

    private fun wears(uid: String) = db.collection("users").document(uid).collection("wears")

    fun wearsFlow(uid: String, limit: Long = 365): Flow<List<Wear>> = callbackFlow {
        val registration = wears(uid).orderBy("wornAt", Query.Direction.DESCENDING).limit(limit)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty().map { doc ->
                    val d = doc.data.orEmpty()
                    Wear(
                        id = doc.id,
                        shelfDocId = d.string("shelfDocId"),
                        name = d.string("name").orEmpty(),
                        brand = d.string("brand").orEmpty(),
                        imageUrl = d.string("imageUrl"),
                        wornAt = d.millis("wornAt") ?: 0L,
                        compliments = d.number("compliments")?.toInt() ?: 0,
                        note = d.string("note"),
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    suspend fun logWear(uid: String, item: SavedFragrance, wornAt: Long = System.currentTimeMillis()) {
        wears(uid).add(
            mapOf(
                "shelfDocId" to item.docId,
                "name" to item.fragrance.name,
                "brand" to item.fragrance.brand,
                "imageUrl" to item.fragrance.imageUrl,
                "wornAt" to wornAt,
                "compliments" to 0,
            ),
        ).await()
    }

    suspend fun addCompliment(uid: String, wearId: String) {
        wears(uid).document(wearId).update("compliments", FieldValue.increment(1)).await()
    }

    suspend fun setNote(uid: String, wearId: String, note: String?) {
        wears(uid).document(wearId).update("note", note?.trim()?.ifEmpty { null }).await()
    }

    suspend fun delete(uid: String, wearId: String) {
        wears(uid).document(wearId).delete().await()
    }
}

/** Summary numbers for the home screen and badges. */
data class WearSummary(
    val total: Int,
    val streakDays: Int,
    val compliments: Int,
    val mostWorn: Pair<String, Int>?,
    val mostComplimented: Pair<String, Int>?,
)

fun summarizeWears(wears: List<Wear>, today: LocalDate = LocalDate.now()): WearSummary {
    val days = wears.map { it.date }.toSet()
    // The streak counts back from today, or from yesterday if nothing is logged yet today.
    var day = if (today in days) today else today.minusDays(1)
    var streak = 0
    while (day in days) {
        streak++
        day = day.minusDays(1)
    }
    val byName = wears.groupBy { it.name }
    return WearSummary(
        total = wears.size,
        streakDays = streak,
        compliments = wears.sumOf { it.compliments },
        mostWorn = byName.mapValues { it.value.size }.maxByOrNull { it.value }?.toPair(),
        mostComplimented = byName.mapValues { e -> e.value.sumOf { it.compliments } }
            .filterValues { it > 0 }.maxByOrNull { it.value }?.toPair(),
    )
}

/**
 * Picks something from the shelf to suggest today: fragrances that suit the
 * current season, favouring ones that haven't been worn for the longest time.
 */
fun suggestForToday(shelf: List<SavedFragrance>, wears: List<Wear>, today: LocalDate = LocalDate.now()): SavedFragrance? {
    if (shelf.isEmpty()) return null
    val season = when (today.monthValue) {
        3, 4, 5 -> "Spring"
        6, 7, 8 -> "Summer"
        9, 10, 11 -> "Fall"
        else -> "Winter"
    }
    val lastWorn = wears.groupBy { it.dedupeKey }.mapValues { e -> e.value.maxOf { it.wornAt } }
    fun seasonScore(f: Fragrance): Double =
        f.seasonRanking.filter { seasonGroup(it.name) == season }.sumOf { it.score }
    return shelf.sortedWith(
        compareByDescending<SavedFragrance> { seasonScore(it.fragrance) > 0 }
            .thenBy { lastWorn[it.fragrance.dedupeKey] ?: 0L }
            .thenByDescending { seasonScore(it.fragrance) },
    ).first()
}
