package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    suspend fun login(email: String, pass: String): Result<User>
    suspend fun register(name: String, email: String, pass: String): Result<User>
    suspend fun signInWithGoogle(idToken: String): Result<User>
    suspend fun updateProfilePhoto(userId: String, imageBytes: ByteArray): Result<User>
    suspend fun logout()
    suspend fun resetPassword(email: String): Result<Unit>
}
