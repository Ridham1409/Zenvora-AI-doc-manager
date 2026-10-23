package com.zenvora.app.presentation.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.PhoneAuthProvider
import com.zenvora.app.core.util.AuthPreferenceManager
import com.zenvora.app.data.auth.AuthResult
import com.zenvora.app.data.auth.FirebaseAuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val verificationId: String? = null,
    val resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    val countdownSeconds: Int = 60,
    val isOtpSent: Boolean = false,
    val isSignedIn: Boolean = false,
    val accountCollisionEmail: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val firebaseAuthRepository: FirebaseAuthRepository,
    private val authPreferenceManager: AuthPreferenceManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isSignedIn = firebaseAuthRepository.isUserSignedIn || authPreferenceManager.isSignedIn.value
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    val isUserSignedIn: Boolean
        get() = firebaseAuthRepository.isUserSignedIn || authPreferenceManager.isSignedIn.value

    val userDisplayIdentifier: String
        get() = firebaseAuthRepository.userDisplayIdentifier

    val userAuthMethod: String
        get() = firebaseAuthRepository.userAuthMethod

    fun sendOtp(
        phoneNumber: String,
        activity: Activity,
        onCodeSentSuccess: (String) -> Unit
    ) {
        val cleanNumber = phoneNumber.trim()
        if (cleanNumber.length < 10) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid mobile number with country code.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }

        firebaseAuthRepository.sendPhoneOtp(
            phoneNumber = cleanNumber,
            activity = activity,
            forceResendingToken = null,
            onCodeSent = { verificationId, token ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOtpSent = true,
                        verificationId = verificationId,
                        resendToken = token,
                        countdownSeconds = 60,
                        errorMessage = null
                    )
                }
                startCountdown()
                onCodeSentSuccess(verificationId)
            },
            onAutoVerified = { user ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSignedIn = true,
                        errorMessage = null,
                        successMessage = "Phone verified automatically!"
                    )
                }
                authPreferenceManager.setSignedIn(true)
            },
            onError = { errorMsg ->
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMsg) }
            }
        )
    }

    fun resendOtp(phoneNumber: String, activity: Activity) {
        val token = _uiState.value.resendToken
        val cleanNumber = phoneNumber.trim()
        if (cleanNumber.length < 10) {
            _uiState.update { it.copy(errorMessage = "Invalid phone number for resend.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        firebaseAuthRepository.sendPhoneOtp(
            phoneNumber = cleanNumber,
            activity = activity,
            forceResendingToken = token,
            onCodeSent = { verificationId, newToken ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        verificationId = verificationId,
                        resendToken = newToken,
                        countdownSeconds = 60,
                        errorMessage = null,
                        successMessage = "New OTP code sent."
                    )
                }
                startCountdown()
            },
            onAutoVerified = {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSignedIn = true,
                        errorMessage = null,
                        successMessage = "Phone verified automatically!"
                    )
                }
                authPreferenceManager.setSignedIn(true)
            },
            onError = { errorMsg ->
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMsg) }
            }
        )
    }

    fun verifyOtp(code: String, onVerifiedSuccess: () -> Unit) {
        val verificationId = _uiState.value.verificationId
        if (verificationId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Verification session expired. Please request a new OTP.") }
            return
        }

        val cleanCode = code.trim()
        if (cleanCode.length != 6) {
            _uiState.update { it.copy(errorMessage = "Please enter the complete 6-digit code.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = firebaseAuthRepository.verifyOtpCode(verificationId, cleanCode)) {
                is AuthResult.Success -> {
                    authPreferenceManager.setSignedIn(true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSignedIn = true,
                            errorMessage = null,
                            successMessage = "Verification successful!"
                        )
                    }
                    onVerifiedSuccess()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is AuthResult.AccountCollision -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            accountCollisionEmail = result.existingEmail,
                            errorMessage = "An account with this email already exists."
                        )
                    }
                }
            }
        }
    }

    fun signInWithGoogle(idToken: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = firebaseAuthRepository.signInWithGoogle(idToken)) {
                is AuthResult.Success -> {
                    authPreferenceManager.setSignedIn(true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSignedIn = true,
                            errorMessage = null,
                            successMessage = "Signed in with Google!"
                        )
                    }
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is AuthResult.AccountCollision -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            accountCollisionEmail = result.existingEmail,
                            errorMessage = "Account conflict: ${result.existingEmail} is already linked with another sign-in method."
                        )
                    }
                }
            }
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = firebaseAuthRepository.signInWithEmail(cleanEmail, password)) {
                is AuthResult.Success -> {
                    authPreferenceManager.setSignedIn(true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSignedIn = true,
                            errorMessage = null,
                            successMessage = "Signed in successfully!"
                        )
                    }
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is AuthResult.AccountCollision -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Account collision detected.") }
                }
            }
        }
    }

    fun signUpWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = firebaseAuthRepository.signUpWithEmail(cleanEmail, password)) {
                is AuthResult.Success -> {
                    authPreferenceManager.setSignedIn(true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSignedIn = true,
                            errorMessage = null,
                            successMessage = "Account created successfully!"
                        )
                    }
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is AuthResult.AccountCollision -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "An account with this email already exists.") }
                }
            }
        }
    }

    fun sendPasswordReset(email: String, onResetSent: () -> Unit) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = firebaseAuthRepository.sendPasswordReset(cleanEmail)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            successMessage = "Password reset link sent to $cleanEmail."
                        )
                    }
                    onResetSent()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is AuthResult.AccountCollision -> {}
            }
        }
    }

    fun setVerificationIdManually(vId: String) {
        _uiState.update { it.copy(verificationId = vId) }
    }

    fun setErrorMessage(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun signOut(onSignedOut: () -> Unit) {
        firebaseAuthRepository.signOut()
        authPreferenceManager.setSignedIn(false)
        _uiState.update { it.copy(isSignedIn = false, verificationId = null, isOtpSent = false) }
        onSignedOut()
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (_uiState.value.countdownSeconds > 0) {
                delay(1000)
                _uiState.update { it.copy(countdownSeconds = it.countdownSeconds - 1) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}
