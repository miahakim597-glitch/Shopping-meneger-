package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.Constants
import com.example.data.local.LoginSessionEntity
import com.example.data.local.UserEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.AuthLocalRepository
import com.example.utils.BiometricHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthGateState {
    LOADING,
    NEEDS_SETUP,
    LOGIN_REQUIRED,
    PIN_LOCKED,
    UNLOCKED,
}

data class AuthUiState(
    val gateState: AuthGateState = AuthGateState.LOADING,
    val owner: UserEntity? = null,
    val sessions: List<LoginSessionEntity> = emptyList(),
    val firebaseUser: FirebaseUser? = null,
    val isSuperAdminVerified: Boolean = false,
    val biometricAvailable: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val isBusy: Boolean = false,
)

private fun FirebaseAuth.authUserFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthViewModel(
    private val authRepo: AuthLocalRepository,
    private val settings: SettingsDataStore,
    private val cloudSyncRepo: CloudSyncRepository,
    private val appContext: Context,
) : ViewModel() {

    private val auth = Firebase.auth
    private val _sessionUnlocked = MutableStateFlow(false)
    private val _pinLocked = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private val _info = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val _biometricAvailable = MutableStateFlow(BiometricHelper.isBiometricAvailable(appContext))

    val preferences: StateFlow<AppPreferences> = settings.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val uiState: StateFlow<AuthUiState> = combine(
        authRepo.ownerFlow,
        authRepo.sessionsFlow,
        auth.authUserFlow(),
        _sessionUnlocked,
        _pinLocked,
    ) { owner, sessions, fbUser, unlocked, pinLocked ->
        val gate = when {
            owner == null -> AuthGateState.NEEDS_SETUP
            !unlocked -> AuthGateState.LOGIN_REQUIRED
            pinLocked -> AuthGateState.PIN_LOCKED
            else -> AuthGateState.UNLOCKED
        }
        AuthUiState(
            gateState = gate,
            owner = owner,
            sessions = sessions,
            firebaseUser = fbUser,
            isSuperAdminVerified = fbUser?.uid == Constants.SUPER_ADMIN_UID,
            biometricAvailable = _biometricAvailable.value,
            error = _error.value,
            infoMessage = _info.value,
            isBusy = _isBusy.value,
        )
    }.combine(_error) { state, err -> state.copy(error = err) }
        .combine(_info) { state, info -> state.copy(infoMessage = info) }
        .combine(_isBusy) { state, busy -> state.copy(isBusy = busy) }
        .combine(_biometricAvailable) { state, bio -> state.copy(biometricAvailable = bio) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AuthUiState())

    fun refreshBiometricStatus() {
        _biometricAvailable.value = BiometricHelper.isBiometricAvailable(appContext)
    }

    fun clearMessages() {
        _error.value = null
        _info.value = null
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { settings.setLanguage(lang) }
    }

    fun createOwnerVault(
        ownerName: String,
        email: String,
        phone: String,
        password: String,
        pin: String,
        recoveryCode: String,
        biometricEnabled: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _error.value = null
            val res = authRepo.createOwnerAccount(
                ownerName = ownerName,
                email = email,
                phone = phone,
                password = password,
                pin = pin,
                recoveryCode = recoveryCode,
                biometricEnabled = biometricEnabled,
            )
            _isBusy.value = false
            res.onSuccess {
                _sessionUnlocked.value = true
                _pinLocked.value = false
            }.onFailure {
                _error.value = it.localizedMessage ?: "Setup failed"
            }
        }
    }

    fun loginWithPassword(identifier: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _error.value = null
            val res = authRepo.loginWithCredentials(identifier, password)
            _isBusy.value = false
            res.onSuccess {
                _sessionUnlocked.value = true
                _pinLocked.value = false
            }.onFailure {
                _error.value = it.localizedMessage ?: "Login failed"
            }
        }
    }

    fun unlockWithPin(pin: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _error.value = null
            val res = authRepo.unlockWithPin(pin)
            _isBusy.value = false
            res.onSuccess {
                _sessionUnlocked.value = true
                _pinLocked.value = false
            }.onFailure {
                _error.value = it.localizedMessage ?: "Invalid PIN"
            }
        }
    }

    fun onBiometricSuccess() {
        viewModelScope.launch {
            _error.value = null
            authRepo.recordBiometricUnlock()
            _sessionUnlocked.value = true
            _pinLocked.value = false
        }
    }

    fun recoverAccount(
        identifier: String,
        recoveryCode: String,
        newPassword: String,
        newPin: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _error.value = null
            val res = authRepo.recoverAccountWithCode(identifier, recoveryCode, newPassword, newPin)
            _isBusy.value = false
            res.onSuccess {
                _sessionUnlocked.value = true
                _pinLocked.value = false
                _info.value = "Account recovered and credentials updated."
            }.onFailure {
                _error.value = it.localizedMessage ?: "Recovery failed"
            }
        }
    }

    fun signInOrRegisterWithGoogle(
        uid: String,
        displayName: String?,
        email: String?,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _error.value = null
            val res = authRepo.signInOrRegisterWithGoogle(uid, displayName, email)
            _isBusy.value = false
            res.onSuccess {
                _sessionUnlocked.value = true
                _pinLocked.value = false
                _info.value = "Google account connected."
                if (uid == Constants.SUPER_ADMIN_UID) {
                    try {
                        val owner = authRepo.getOwner()
                        val prefs = settings.preferences.first()
                        cloudSyncRepo.syncShopProfile(owner?.email, owner?.phone, prefs.language)
                    } catch (_: Exception) {
                        // Silent background sync failure when offline
                    }
                }
            }.onFailure {
                _error.value = it.localizedMessage ?: "Google sign-in failed"
            }
        }
    }

    fun onGoogleVerified(uid: String) {
        viewModelScope.launch {
            authRepo.linkFirebaseUid(uid)
            _info.value = "Google account connected."
            if (uid == Constants.SUPER_ADMIN_UID) {
                try {
                    val owner = authRepo.getOwner()
                    val prefs = settings.preferences.first()
                    cloudSyncRepo.syncShopProfile(owner?.email, owner?.phone, prefs.language)
                } catch (_: Exception) {
                    // Silent background sync failure when offline
                }
            }
        }
    }

    fun setAuthError(msg: String) {
        _error.value = msg
    }

    fun lockNow() {
        if (_sessionUnlocked.value) {
            _pinLocked.value = true
        }
    }

    fun onAppBackgrounded() {
        viewModelScope.launch {
            settings.setLastBackgroundAt(System.currentTimeMillis())
        }
    }

    fun onAppResumed() {
        refreshBiometricStatus()
        viewModelScope.launch {
            val prefs = settings.preferences.first()
            if (_sessionUnlocked.value && prefs.autoLockMinutes >= 0 && prefs.lastBackgroundAt > 0L) {
                val elapsed = System.currentTimeMillis() - prefs.lastBackgroundAt
                val threshold = if (prefs.autoLockMinutes == 0) 1000L else prefs.autoLockMinutes * 60_000L
                if (elapsed >= threshold) {
                    _pinLocked.value = true
                }
            }
        }
    }

    fun secureLogout() {
        viewModelScope.launch {
            authRepo.logoutSession()
            _sessionUnlocked.value = false
            _pinLocked.value = false
        }
    }
}
