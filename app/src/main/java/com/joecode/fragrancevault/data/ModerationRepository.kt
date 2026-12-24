package com.joecode.fragrancevault.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Community submissions and the admin tools around them.
 *
 * Flow: a user submits a fragrance into `fragrances_pending`, or suggests a
 * fix in `corrections`. The catalogue bot (tools/catalogue-bot, run by GitHub
 * Actions every six hours) checks them and publishes, merges or rejects them
 * with no person involved. Admins can still review a submission by hand before
 * the bot gets to it. Super admins (`superAdmin: true`) manage admin access.
 */
class ModerationRepository(private val db: FirebaseFirestore) {

    suspend fun submit(uid: String, fragrance: Fragrance) {
        val doc = fragrance.toMap() + mapOf(
            "submittedBy" to uid,
            "submittedAt" to System.currentTimeMillis(),
            "status" to "pending",
            "isCustom" to true,
        )
        db.collection("fragrances_pending").add(doc).await()
    }

    suspend fun pending(): List<PendingSubmission> =
        db.collection("fragrances_pending").whereEqualTo("status", "pending").get().await()
            .documents.map { doc ->
                val data = doc.data.orEmpty()
                PendingSubmission(
                    docId = doc.id,
                    fragrance = data.toFragrance(doc.id),
                    submittedBy = data.string("submittedBy"),
                    submittedAt = data.millis("submittedAt"),
                )
            }
            .sortedByDescending { it.submittedAt ?: 0L }

    suspend fun approve(submission: PendingSubmission, edited: Fragrance, adminUid: String) {
        val published = edited.toMap() + mapOf(
            "submittedBy" to submission.submittedBy,
            "submittedAt" to submission.submittedAt,
            "approvedBy" to adminUid,
            "approvedAt" to System.currentTimeMillis(),
            "isCustom" to true,
        )
        db.runBatch { batch ->
            batch.set(db.collection("fragrances").document(), published)
            batch.delete(db.collection("fragrances_pending").document(submission.docId))
        }.await()
    }

    suspend fun reject(submission: PendingSubmission, reason: String, adminUid: String) {
        val rejected = submission.fragrance.toMap() + mapOf(
            "submittedBy" to submission.submittedBy,
            "submittedAt" to submission.submittedAt,
            "status" to "rejected",
            "rejectReason" to reason,
            "rejectedBy" to adminUid,
            "rejectedAt" to System.currentTimeMillis(),
        )
        db.runBatch { batch ->
            batch.set(db.collection("fragrances_rejected").document(), rejected)
            batch.delete(db.collection("fragrances_pending").document(submission.docId))
        }.await()
    }

    /** Returns the caller's admin record, or null if they are not an admin. */
    suspend fun adminRecord(uid: String): AdminEntry? {
        val doc = db.collection("admins").document(uid).get().await()
        if (!doc.exists()) return null
        return AdminEntry(uid, doc.getString("email"), doc.getBoolean("superAdmin") == true)
    }

    suspend fun admins(): List<AdminEntry> =
        db.collection("admins").get().await().documents.map {
            AdminEntry(it.id, it.getString("email"), it.getBoolean("superAdmin") == true)
        }.sortedWith(compareByDescending<AdminEntry> { it.superAdmin }.thenBy { it.email })

    sealed interface GrantResult {
        data class Granted(val email: String) : GrantResult
        data object NoSuchUser : GrantResult
        data object AlreadyAdmin : GrantResult
    }

    suspend fun grantAdmin(email: String, grantedBy: String): GrantResult {
        val normalized = email.trim().lowercase()
        val match = db.collection("users").whereEqualTo("email", normalized).limit(1).get().await()
            .documents.firstOrNull() ?: return GrantResult.NoSuchUser
        val adminRef = db.collection("admins").document(match.id)
        if (adminRef.get().await().exists()) return GrantResult.AlreadyAdmin
        adminRef.set(
            mapOf(
                "email" to normalized,
                "grantedBy" to grantedBy,
                "grantedAt" to System.currentTimeMillis(),
                "superAdmin" to false,
            ),
        ).await()
        return GrantResult.Granted(normalized)
    }

    suspend fun revokeAdmin(uid: String) {
        db.collection("admins").document(uid).delete().await()
    }

    /** True once someone has claimed the owner role, after which only super admins can grant access. */
    suspend fun ownerClaimed(): Boolean = db.collection("meta").document("owner").get().await().exists()

    /**
     * Makes the signed-in account the first super admin of a new database.
     * Security rules only allow this while meta/owner doesn't exist, and the
     * admin record and meta/owner are written in one batch.
     */
    suspend fun claimOwnership(uid: String, email: String?) {
        val batch = db.batch()
        batch.set(
            db.collection("admins").document(uid),
            mapOf("superAdmin" to true, "email" to email?.lowercase(), "grantedAt" to FieldValue.serverTimestamp(), "grantedBy" to uid),
        )
        batch.set(db.collection("meta").document("owner"), mapOf("uid" to uid, "claimedAt" to FieldValue.serverTimestamp()))
        batch.commit().await()
    }

    /** Closes the owner claim on a database that already had super admins before it existed. */
    suspend fun closeOwnerClaim(uid: String) {
        if (!ownerClaimed()) {
            db.collection("meta").document("owner").set(mapOf("uid" to uid, "claimedAt" to FieldValue.serverTimestamp())).await()
        }
    }

    /**
     * Adds catalogue entries that aren't there yet, matched by house and name,
     * so it can run again safely. Returns how many were added.
     */
    suspend fun importCatalogue(entries: List<Fragrance>, existing: List<Fragrance>): Int {
        val known = existing.map { it.dedupeKey }.toHashSet()
        val fresh = entries.filter { it.dedupeKey !in known }
        fresh.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { f ->
                batch.set(db.collection("fragrances").document(f.id), f.toMap() + ("source" to "starter"))
            }
            batch.commit().await()
        }
        return fresh.size
    }

    suspend fun botStatus(): BotStatus? {
        val doc = db.collection("meta").document("bot").get().await()
        if (!doc.exists()) return null
        val d = doc.data.orEmpty()
        fun n(k: String) = (d[k] as? Number)?.toInt() ?: 0
        return BotStatus(
            lastRun = doc.getTimestamp("lastRun")?.toDate()?.time,
            catalogueSize = n("catalogueSize"),
            published = n("published"),
            merged = n("merged"),
            rejected = n("rejected"),
            corrected = n("corrected"),
        )
    }

    suspend fun suggestCorrection(uid: String, fragranceId: String, field: String, value: String) {
        db.collection("corrections").add(
            mapOf(
                "fragranceId" to fragranceId,
                "field" to field,
                "value" to value.trim(),
                "submittedBy" to uid,
                "status" to "open",
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
    }
}

/** Summary of the catalogue bot's last run, from meta/bot. */
data class BotStatus(
    val lastRun: Long?,
    val catalogueSize: Int,
    val published: Int,
    val merged: Int,
    val rejected: Int,
    val corrected: Int,
)

/** Fields users can suggest corrections for, with the label shown in the app. */
val CORRECTABLE_FIELDS = listOf(
    "longevity" to "Longevity",
    "sillage" to "Sillage",
    "year" to "Release year",
    "country" to "Country",
    "price" to "Price (USD)",
    "oilType" to "Concentration",
    "gender" to "Gender",
    "perfumers" to "Perfumer",
)
