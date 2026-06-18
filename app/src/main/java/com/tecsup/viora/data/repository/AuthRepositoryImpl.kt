package com.tecsup.viora.data.repository

import android.content.Context
import android.net.Uri
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.tecsup.viora.R
import com.tecsup.viora.domain.model.User
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.data.firestore.FirestorePaths
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val firebaseUser = auth.currentUser
            if (firebaseUser == null) {
                trySend(null)
            } else {
                launch {
                    trySend(resolveUser(firebaseUser.toUser()))
                }
            }
        }
        firebaseAuth.addAuthStateListener(listener)
        firebaseAuth.currentUser?.let { user ->
            launch { trySend(resolveUser(user.toUser())) }
        }
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    override suspend fun login(email: String, pass: String): Result<User> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, pass).await()
            val firebaseUser = result.user ?: throw Exception("Usuario no encontrado")
            val user = resolveUser(firebaseUser.toUser())
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseError(e)))
        }
    }

    override suspend fun register(name: String, email: String, pass: String): Result<User> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, pass).await()
            val firebaseUser = result.user ?: throw Exception("Error al crear usuario")

            firebaseUser.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(name).build()
            ).await()

            firebaseUser.sendEmailVerification().await()

            val user = User(
                id = firebaseUser.uid,
                name = name,
                email = firebaseUser.email ?: email,
                photoUrl = firebaseUser.photoUrl?.toString()
            )
            saveUserDocument(user)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseError(e)))
        }
    }

    override suspend fun signInWithGoogle(idToken: String): Result<User> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val firebaseUser = result.user ?: throw Exception("Error al iniciar sesión con Google")

            val user = User(
                id = firebaseUser.uid,
                name = firebaseUser.displayName ?: "",
                email = firebaseUser.email ?: "",
                photoUrl = firebaseUser.photoUrl?.toString()
            )
            saveUserDocument(user)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseError(e)))
        }
    }

    override suspend fun logout() {
        firebaseAuth.signOut()
        signOutGoogle()
    }

    private suspend fun signOutGoogle() {
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(context.getString(R.string.default_web_client_id))
                .requestEmail()
                .build()
            GoogleSignIn.getClient(context, gso).signOut().await()
        } catch (_: Exception) {
            // Ignorar si no había sesión de Google activa
        }
    }

    override suspend fun updateProfilePhoto(userId: String, imageBytes: ByteArray): Result<User> {
        return try {
            val ref = storage.reference.child("users/$userId/profile.jpg")
            ref.putBytes(imageBytes).await()
            val downloadUrl = ref.downloadUrl.await().toString()

            firebaseAuth.currentUser?.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setPhotoUri(Uri.parse(downloadUrl))
                    .build()
            )?.await()

            firestore.collection(FirestorePaths.USERS).document(userId)
                .update("photoUrl", downloadUrl)
                .await()

            val current = firebaseAuth.currentUser?.toUser()
                ?: return Result.failure(Exception("Usuario no encontrado"))
            Result.success(
                resolveUser(current.copy(photoUrl = downloadUrl))
            )
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo actualizar la foto: ${e.localizedMessage}"))
        }
    }

    override suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseError(e)))
        }
    }

    private suspend fun resolveUser(user: User): User {
        val doc = firestore.collection(FirestorePaths.USERS).document(user.id).get().await()
        return if (doc.exists()) {
            user.copy(
                name = doc.getString("name") ?: user.name,
                photoUrl = doc.getString("photoUrl")?.takeIf { it.isNotBlank() } ?: user.photoUrl
            )
        } else {
            saveUserDocument(user)
            user
        }
    }

    private suspend fun saveUserDocument(user: User) {
        firestore.collection(FirestorePaths.USERS).document(user.id).set(
            mapOf(
                "name" to user.name,
                "email" to user.email,
                "photoUrl" to (user.photoUrl ?: ""),
                "createdAt" to user.createdAt
            )
        ).await()
    }

    private fun com.google.firebase.auth.FirebaseUser.toUser() = User(
        id = uid,
        name = displayName ?: "",
        email = email ?: "",
        photoUrl = photoUrl?.toString()
    )

    private fun mapFirebaseError(e: Exception): String = when {
        e.message?.contains("ERROR_INVALID_EMAIL", true) == true -> "Correo electrónico inválido."
        e.message?.contains("ERROR_WRONG_PASSWORD", true) == true -> "Contraseña incorrecta."
        e.message?.contains("ERROR_USER_NOT_FOUND", true) == true -> "No existe una cuenta con ese correo."
        e.message?.contains("ERROR_EMAIL_ALREADY_IN_USE", true) == true -> "Ese correo ya está registrado."
        e.message?.contains("ERROR_WEAK_PASSWORD", true) == true -> "La contraseña debe tener al menos 6 caracteres."
        e.message?.contains("ERROR_INVALID_CREDENTIAL", true) == true -> "Credenciales inválidas. Verifica tus datos."
        e.message?.contains("network", true) == true -> "Sin conexión. Revisa tu internet."
        else -> e.message ?: "Error de autenticación."
    }
}
