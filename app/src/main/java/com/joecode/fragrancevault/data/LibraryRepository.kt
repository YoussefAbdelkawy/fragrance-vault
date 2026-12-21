package com.joecode.fragrancevault.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** A user's shelf (users/{uid}/collection) and wishlist (users/{uid}/wishlist). */
class LibraryRepository(private val db: FirebaseFirestore) {

    private fun shelf(uid: String) = db.collection("users").document(uid).collection("collection")
    private fun wishlist(uid: String) = db.collection("users").document(uid).collection("wishlist")

    fun shelfFlow(uid: String): Flow<List<SavedFragrance>> = listen(shelf(uid))
    fun wishlistFlow(uid: String): Flow<List<SavedFragrance>> = listen(wishlist(uid))

    suspend fun addToShelf(uid: String, fragrance: Fragrance, type: BottleType = BottleType.FullBottle) {
        val entry = fragrance.toMap() + mapOf(
            "addedAt" to System.currentTimeMillis(),
            "type" to type.key,
            "status" to "owned",
        )
        shelf(uid).add(entry).await()
    }

    suspend fun addToWishlist(uid: String, fragrance: Fragrance, type: BottleType, priority: Priority, note: String?) {
        val entry = fragrance.toMap() + mapOf(
            "addedAt" to System.currentTimeMillis(),
            "type" to type.key,
            "priority" to priority.key,
            "personalNote" to note?.trim()?.ifBlank { null },
        )
        wishlist(uid).add(entry).await()
    }

    suspend fun updateWishlistItem(uid: String, docId: String, priority: Priority, note: String?) {
        wishlist(uid).document(docId).update(
            mapOf(
                "priority" to priority.key,
                "personalNote" to note?.trim()?.ifBlank { null },
            ),
        ).await()
    }

    suspend fun removeFromShelf(uid: String, docId: String) {
        shelf(uid).document(docId).delete().await()
    }

    suspend fun removeFromWishlist(uid: String, docId: String) {
        wishlist(uid).document(docId).delete().await()
    }

    /** Moves a wishlist item onto the shelf in a single batch, so it can't end up in both or neither. */
    suspend fun moveToShelf(uid: String, item: SavedFragrance) {
        val entry = item.fragrance.toMap() + mapOf(
            "addedAt" to System.currentTimeMillis(),
            "type" to item.type.key,
            "status" to "owned",
        )
        db.runBatch { batch ->
            batch.set(shelf(uid).document(), entry)
            batch.delete(wishlist(uid).document(item.docId))
        }.await()
    }

    private fun listen(ref: CollectionReference): Flow<List<SavedFragrance>> = callbackFlow {
        val registration = ref.orderBy("addedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty().map { it.data.orEmpty().toSaved(it.id) }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }
}
