package com.camiguinmarket.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firebase Authentication on the free Spark plan.
 * Handles registration, login, logout, email verification, password reset and sessions.
 */
class AuthRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    val currentUser: FirebaseUser? get() = auth.currentUser
    val uid: String? get() = auth.currentUser?.uid
    val email: String? get() = auth.currentUser?.email

    /** Firebase keeps the session across app restarts, so this is the session source of truth. */
    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String): FirebaseUser? =
        auth.signInWithEmailAndPassword(email.trim(), password).await().user

    suspend fun register(email: String, password: String, displayName: String): FirebaseUser? {
        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
        if (user != null && displayName.isNotBlank()) {
            val change = UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .build()
            user.updateProfile(change).await()
        }
        return user
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun sendEmailVerification() {
        auth.currentUser?.sendEmailVerification()?.await()
    }

    /** Re-reads the account so a freshly verified email unlocks the app. */
    suspend fun reload(): FirebaseUser? {
        val user = auth.currentUser ?: return null
        user.reload().await()
        return auth.currentUser
    }

    /** Fresh ID token for the media Worker. */
    suspend fun idToken(forceRefresh: Boolean = false): String? =
        auth.currentUser?.getIdToken(forceRefresh)?.await()?.token

    fun signOut() {
        auth.signOut()
    }

    fun friendlyError(error: Throwable): String = when (error) {
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
        is FirebaseAuthUserCollisionException -> "That email already has an account. Try signing in."
        is FirebaseAuthInvalidUserException -> "No account found for that email."
        is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
        is FirebaseAuthException ->
            when (error.errorCode) {
                "ERROR_NETWORK_REQUEST_FAILED" -> "No internet connection. Try again."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a minute and try again."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "That email already has an account."
                else -> error.message ?: "Sign-in failed. Try again."
            }
        else -> error.message ?: "Something went wrong. Try again."
    }
}
