package com.tecsup.viora.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.User
import com.tecsup.viora.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _resetEmailSent = MutableStateFlow(false)
    val resetEmailSent: StateFlow<Boolean> = _resetEmailSent.asStateFlow()

    private val _verificationEmailSent = MutableStateFlow(false)
    val verificationEmailSent: StateFlow<Boolean> = _verificationEmailSent.asStateFlow()

    init {
        viewModelScope.launch {
            repository.currentUser.collect { _user.value = it }
        }
    }

    fun login(email: String, pass: String) {
        val normalizedEmail = AuthCredentialsValidator.normalizeEmail(email)
        AuthCredentialsValidator.validateEmail(normalizedEmail)?.let {
            _error.value = it
            return
        }
        AuthCredentialsValidator.validatePassword(pass)?.let {
            _error.value = it
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            repository.login(normalizedEmail, pass)
                .onSuccess { _user.value = it }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun register(name: String, email: String, pass: String, confirmPass: String) {
        AuthCredentialsValidator.validateName(name)?.let {
            _error.value = it
            return
        }
        val normalizedEmail = AuthCredentialsValidator.normalizeEmail(email)
        AuthCredentialsValidator.validateEmail(normalizedEmail)?.let {
            _error.value = it
            return
        }
        AuthCredentialsValidator.validatePassword(pass, forRegistration = true)?.let {
            _error.value = it
            return
        }
        AuthCredentialsValidator.validatePasswordConfirmation(pass, confirmPass)?.let {
            _error.value = it
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _verificationEmailSent.value = false
            repository.register(name.trim(), normalizedEmail, pass)
                .onSuccess {
                    _user.value = it
                    _verificationEmailSent.value = true
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            repository.signInWithGoogle(idToken)
                .onSuccess { _user.value = it }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun resetPassword(email: String) {
        val normalizedEmail = AuthCredentialsValidator.normalizeEmail(email)
        AuthCredentialsValidator.validateEmail(normalizedEmail)?.let {
            _error.value = it
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _resetEmailSent.value = false
            repository.resetPassword(normalizedEmail)
                .onSuccess { _resetEmailSent.value = true }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun reportError(message: String) {
        _error.value = message
    }

    fun updateProfilePhoto(imageBytes: ByteArray, onResult: (String?) -> Unit = {}) {
        val userId = _user.value?.id ?: run {
            onResult("No hay sesión activa")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            repository.updateProfilePhoto(userId, imageBytes)
                .onSuccess {
                    _user.value = it
                    onResult(null)
                }
                .onFailure { onResult(it.message) }
            _isLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _user.value = null
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearResetState() {
        _resetEmailSent.value = false
        _verificationEmailSent.value = false
    }
}
