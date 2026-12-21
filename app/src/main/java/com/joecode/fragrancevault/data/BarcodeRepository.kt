package com.joecode.fragrancevault.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Barcode lookups. The catalogue has no barcodes, so the original scanner
 * typed the number into the name search and never found anything. Scanned
 * codes are now linked to a catalogue entry in `barcodes/{code}` the first
 * time a user picks the matching fragrance, and found directly after that.
 *
 * Needs a Firestore rule allowing signed-in users to read `barcodes` and
 * create (not overwrite) documents there.
 */
class BarcodeRepository(private val db: FirebaseFirestore) {

    suspend fun lookup(code: String, catalogue: List<Fragrance>): Fragrance? {
        return try {
            val doc = db.collection("barcodes").document(code).get().await()
            val id = doc.getString("fragranceId") ?: return null
            catalogue.firstOrNull { it.id == id }
        } catch (e: Exception) {
            Log.w("BarcodeRepository", "Barcode lookup failed", e)
            null
        }
    }

    suspend fun link(code: String, fragranceId: String, uid: String) {
        try {
            db.collection("barcodes").document(code).set(
                mapOf("fragranceId" to fragranceId, "addedBy" to uid, "addedAt" to System.currentTimeMillis()),
            ).await()
        } catch (e: Exception) {
            Log.w("BarcodeRepository", "Could not save barcode link", e)
        }
    }
}
