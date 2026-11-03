package com.zenvora.app.data.auth

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : AuthResult<Nothing>()
    data class AccountCollision(val existingEmail: String?, val cause: Throwable? = null) : AuthResult<Nothing>()
}

sealed class PhoneOtpState {
    data object Idle : PhoneOtpState()
    data object Sending : PhoneOtpState()
    data class CodeSent(
        val verificationId: String,
        val token: PhoneAuthProvider.ForceResendingToken
    ) : PhoneOtpState()
    data class AutoVerified(val user: FirebaseUser) : PhoneOtpState()
    data class Error(val message: String, val cause: Throwable? = null) : PhoneOtpState()
}

/**
 * Repository governing Firebase Authentication for Zenvora.
 * Strictly supports ONLY two methods:
 * 1. Mobile Number OTP (Firebase Phone Authentication)
 * 2. Continue with Google (Google Sign-In + Firebase Auth)
 *
 * Privacy Guarantees:
 * - Authentication merely identifies the user session.
 * - ZERO local documents, metadata, or search indexes are ever uploaded to Firebase.
 * - Logout signs out session without touching local Room database records.
 */
@Singleton
class FirebaseAuthRepository @Inject constructor() {

    private val auth: FirebaseAuth? by lazy {
        try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    val isUserSignedIn: Boolean
        get() = auth?.currentUser != null

    val userDisplayIdentifier: String
        get() {
            val user = currentUser ?: return "Guest User"
            return user.phoneNumber
                ?: user.displayName
                ?: user.email
                ?: "Authenticated User"
        }

    val userAuthMethod: String
        get() {
            val user = currentUser ?: return "Local Only"
            val providerData = user.providerData
            for (userInfo in providerData) {
                when (userInfo.providerId) {
                    "google.com" -> return "Google"
                    "password" -> return "Email"
                    "phone" -> return "Mobile OTP"
                }
            }
            return if (!user.email.isNullOrBlank()) "Email" else if (user.phoneNumber != null) "Mobile OTP" else "Google"
        }

    /**
     * Observes Firebase Authentication state changes across app lifecycle.
     */
    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth?.addAuthStateListener(listener) ?: trySend(null)
        awaitClose {
            auth?.removeAuthStateListener(listener)
        }
    }

    /**
     * Initiates Firebase Phone Number verification.
     */
    fun sendPhoneOtp(
        phoneNumber: String,
        activity: Activity,
        forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null,
        onCodeSent: (String, PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onError("Firebase Authentication is uninitialized. Please verify google-services.json configuration.")
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                // Auto-retrieval or instant verification
                val smsCode = credential.smsCode
                if (smsCode != null) {
                    // Sign in with the auto-retrieved credential
                    signInWithCredential(credential, { user ->
                        onAutoVerified(user)
                    }, { errorMsg ->
                        onError(errorMsg)
                    })
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val errorMsg = when (e) {
                    is FirebaseAuthInvalidCredentialsException -> "Invalid phone number format or country code."
                    is FirebaseTooManyRequestsException -> "SMS quota exceeded or too many attempts. Please try again later."
                    else -> e.localizedMessage ?: "Failed to send verification SMS."
                }
                onError(errorMsg)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeSent(verificationId, token)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(phoneNumber.trim())
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (forceResendingToken != null) {
            optionsBuilder.setForceResendingToken(forceResendingToken)
        }

        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    }

    /**
     * Verifies the 6-digit OTP code against the verification ID.
     */
    suspend fun verifyOtpCode(verificationId: String, code: String): AuthResult<FirebaseUser> {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Authentication is not available.")

        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, code.trim())
            val authResult = firebaseAuth.signInWithCredential(credential).await()
            val user = authResult.user
            if (user != null) {
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Verification failed: User record could not be retrieved.")
            }
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("The SMS code entered is incorrect or has expired.", e)
        } catch (e: FirebaseTooManyRequestsException) {
            AuthResult.Error("Too many unsuccessful verification attempts. Please wait before retrying.", e)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Authentication failed.", e)
        }
    }

    /**
     * Authenticates with Google ID Token obtained from Google Sign-In client.
     */
    suspend fun signInWithGoogle(idToken: String): AuthResult<FirebaseUser> {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Authentication is not available.")

        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = firebaseAuth.signInWithCredential(credential).await()
            val user = authResult.user
            if (user != null) {
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Google Sign-In failed: Null Firebase user.")
            }
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.AccountCollision(
                existingEmail = e.email,
                cause = e
            )
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("Invalid Google credential: ${e.localizedMessage}", e)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Google Sign-In failed.", e)
        }
    }

    /**
     * Authenticates an existing user using Email and Password via Firebase Auth.
     */
    suspend fun signInWithEmail(email: String, password: String): AuthResult<FirebaseUser> {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Authentication is not available.")

        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = authResult.user
            if (user != null) {
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Sign in failed: Null user returned.")
            }
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.Error("No account found with this email. Please create an account.", e)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("Invalid email or password. Please verify your credentials.", e)
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error("Network error. Please check your internet connection.", e)
        } catch (e: FirebaseTooManyRequestsException) {
            AuthResult.Error("Too many attempts. Access is temporarily disabled. Please reset password or try again later.", e)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Sign-in failed.", e)
        }
    }

    /**
     * Creates a new user account with Email and Password via Firebase Auth.
     */
    suspend fun signUpWithEmail(email: String, password: String): AuthResult<FirebaseUser> {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Authentication is not available.")

        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = authResult.user
            if (user != null) {
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Account creation failed: Null user returned.")
            }
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.Error("An account with this email already exists. Please sign in instead.", e)
        } catch (e: FirebaseAuthWeakPasswordException) {
            AuthResult.Error("Password is too weak. It should be at least 6 characters.", e)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("The email address is badly formatted.", e)
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error("Network error. Please check your internet connection.", e)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Account creation failed.", e)
        }
    }

    /**
     * Sends password reset email link via Firebase Auth.
     */
    suspend fun sendPasswordReset(email: String): AuthResult<Unit> {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Authentication is not available.")

        return try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            AuthResult.Success(Unit)
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.Error("No account found with this email address.", e)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("The email address is badly formatted.", e)
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error("Network error. Please check your internet connection.", e)
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Failed to send reset email.", e)
        }
    }

    private fun signInWithCredential(
        credential: AuthCredential,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val firebaseAuth = auth ?: run {
            onError("Firebase Authentication is not available.")
            return
        }
        firebaseAuth.signInWithCredential(credential)
            .addOnSuccessListener { authResult ->
                authResult.user?.let(onSuccess) ?: onError("Failed to retrieve authenticated user.")
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Sign-in failed.")
            }
    }

    /**
     * Signs out the current user session from Firebase.
     * Preserves all local Room documents and preferences.
     */
    fun signOut() {
        try {
            auth?.signOut()
        } catch (_: Exception) {
            // Best effort sign-out
        }
    }

    /**
     * Deletes the active user account from Firebase.
     * Preserves all local Room documents and preferences (shared device library).
     */
    suspend fun deleteAccount(): Result<Unit> {
        val user = currentUser ?: return Result.failure(IllegalStateException("No authenticated user session found"))
        val uid = user.uid
        return try {
            try {
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .set(
                        mapOf(
                            "isDeleted" to true,
                            "deletedAt" to System.currentTimeMillis(),
                            "status" to "DELETED",
                            "isAppUninstalled" to true
                        ),
                        com.google.firebase.firestore.SetOptions.merge()
                    ).await()
            } catch (_: Exception) {
                // Continue with auth deletion even if Firestore update encounters network issue
            }
            user.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
