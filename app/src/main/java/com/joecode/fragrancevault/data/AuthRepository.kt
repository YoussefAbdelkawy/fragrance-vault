package com.joecode.fragrancevault.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AppUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val isGuest: Boolean,
)

class AuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    val currentUser: AppUser? get() = auth.currentUser?.toAppUser()

    val userFlow: Flow<AppUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAppUser()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val user = auth.signInWithCredential(credential).await().user
        user?.let { saveProfile(it) }
    }

    suspend fun signInWithEmail(email: String, password: String) {
        val user = auth.signInWithEmailAndPassword(email, password).await().user
        user?.let { saveProfile(it) }
    }

    suspend fun createAccount(email: String, password: String) {
        val user = auth.createUserWithEmailAndPassword(email, password).await().user
        user?.let { saveProfile(it) }
    }

    suspend fun signInAsGuest() {
        auth.signInAnonymously().await()
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun signOut() = auth.signOut()

    /**
     * Keeps users/{uid} up to date with the account's email. The admin panel
     * finds people by email here, and the original app never wrote it, which
     * is why "grant admin by email" could never find anyone.
     */
    private suspend fun saveProfile(user: FirebaseUser) {
        if (user.isAnonymous) return
        val profile = mapOf(
            "email" to user.email?.lowercase(),
            "displayName" to user.displayName,
            "lastSignInAt" to FieldValue.serverTimestamp(),
        )
        try {
            db.collection("users").document(user.uid).set(profile, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w("AuthRepository", "Could not save user profile", e)
        }
    }

    private fun FirebaseUser.toAppUser() = AppUser(
        uid = uid,
        email = email,
        displayName = displayName,
        isGuest = isAnonymous,
    )
}
