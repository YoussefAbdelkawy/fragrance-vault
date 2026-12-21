package com.joecode.fragrancevault.ui.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.joecode.fragrancevault.R

sealed interface GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Failed(val message: String) : GoogleSignInResult
}

/**
 * Google sign-in through Credential Manager, which replaces the deprecated
 * GoogleSignIn API the original app used. The web client ID comes from
 * google-services.json via the generated `default_web_client_id` string.
 */
suspend fun requestGoogleIdToken(activityContext: Context): GoogleSignInResult {
    val option = GetSignInWithGoogleOption.Builder(
        serverClientId = activityContext.getString(R.string.default_web_client_id),
    ).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(activityContext)
            .getCredential(activityContext, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleSignInResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleSignInResult.Failed("Google didn't return an account. Try again.")
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled
    } catch (e: NoCredentialException) {
        GoogleSignInResult.Failed("No Google account is available on this device.")
    } catch (e: Exception) {
        GoogleSignInResult.Failed("Google sign-in failed. Check your connection and try again.")
    }
}
