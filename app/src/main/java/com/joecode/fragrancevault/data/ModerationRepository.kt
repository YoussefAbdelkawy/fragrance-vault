package com.joecode.fragrancevault.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Community submissions and the admin tools around them.
 *
 * Flow: a user submits a fragrance into `fragrances_pending`. An admin (a
 * document in `admins/{uid}`) edits it if needed, then approves it into
 * `fragrances` or rejects it into `fragrances_rejected`. Super admins
 * (`superAdmin: true`) can grant and revoke admin access.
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
}
