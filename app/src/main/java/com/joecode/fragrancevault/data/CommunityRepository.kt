package com.joecode.fragrancevault.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** A short public review, stored in the top-level reviews collection. */
data class Review(
    val id: String,
    val uid: String,
    val author: String,
    val name: String,
    val brand: String,
    val rating: Int,
    val text: String,
    val createdAt: Long,
)

const val REVIEW_MAX_LENGTH = 500

/** Returns an error message, or null when the review can be posted. */
fun validateReview(name: String, brand: String, rating: Int, text: String): String? = when {
    name.isBlank() || brand.isBlank() -> "Add the fragrance name and house."
    rating !in 1..5 -> "Pick a rating from 1 to 5."
    text.isBlank() -> "Write a few words about it."
    text.length > REVIEW_MAX_LENGTH -> "Keep it under $REVIEW_MAX_LENGTH characters."
    else -> null
}

class CommunityRepository(private val db: FirebaseFirestore) {

    private val reviews get() = db.collection("reviews")

    fun latestFlow(limit: Long = 50): Flow<List<Review>> = callbackFlow {
        val registration = reviews.orderBy("createdAt", Query.Direction.DESCENDING).limit(limit)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty().map { doc ->
                    val d = doc.data.orEmpty()
                    Review(
                        id = doc.id,
                        uid = d.string("uid").orEmpty(),
                        author = d.string("author") ?: "Collector",
                        name = d.string("name").orEmpty(),
                        brand = d.string("brand").orEmpty(),
                        rating = d.number("rating")?.toInt() ?: 0,
                        text = d.string("text").orEmpty(),
                        createdAt = d.millis("createdAt") ?: 0L,
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    suspend fun post(user: AppUser, name: String, brand: String, rating: Int, text: String) {
        reviews.add(
            mapOf(
                "uid" to user.uid,
                "author" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore('@') ?: "Collector"),
                "name" to name.trim(),
                "brand" to brand.trim(),
                "rating" to rating,
                "text" to text.trim(),
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
    }

    suspend fun delete(id: String) {
        reviews.document(id).delete().await()
    }
}
