package com.joecode.fragrancevault.ui.auth

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.joecode.fragrancevault.data.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var info by mutableStateOf<String?>(null)
        private set

    fun clearMessages() {
        error = null
        info = null
    }

    fun showError(message: String) {
        error = message
    }

    fun signInWithGoogle(idToken: String) = run { auth.signInWithGoogle(idToken) }

    fun signInAsGuest() = run { auth.signInAsGuest() }

    fun submitEmail(email: String, password: String, createAccount: Boolean) {
        val emailError = validateEmail(email)
        val passwordError = validatePassword(password)
        if (emailError != null || passwordError != null) {
            error = emailError ?: passwordError
            return
        }
        run {
            if (createAccount) auth.createAccount(email.trim(), password)
            else auth.signInWithEmail(email.trim(), password)
        }
    }

    fun resetPassword(email: String) {
        validateEmail(email)?.let { error = it; return }
        run {
            auth.sendPasswordReset(email.trim())
            info = "We sent a reset link to ${email.trim()}."
        }
    }

    private fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        info = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                error = friendlyMessage(e)
            } finally {
                busy = false
            }
        }
    }

    companion object {
        fun validateEmail(email: String): String? = when {
            email.isBlank() -> "Enter your email address."
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "That email address doesn't look right."
            else -> null
        }

        fun validatePassword(password: String): String? = when {
            password.isEmpty() -> "Enter your password."
            password.length < 6 -> "Use at least 6 characters."
            else -> null
        }

        fun friendlyMessage(e: Exception): String = when (e) {
            is FirebaseAuthWeakPasswordException -> "Choose a stronger password."
            is FirebaseAuthInvalidUserException,
            is FirebaseAuthInvalidCredentialsException -> "That email and password don't match an account."
            is FirebaseAuthUserCollisionException -> "An account with this email already exists. Sign in instead."
            else -> "Something went wrong. Check your connection and try again."
        }
    }
}
