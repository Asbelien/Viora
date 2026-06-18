package com.tecsup.viora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.tecsup.viora.data.firestore.FirestorePaths
import com.tecsup.viora.domain.model.Ingredient
import com.tecsup.viora.domain.repository.PantryRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PantryRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : PantryRepository {

    override fun getIngredients(userId: String): Flow<List<Ingredient>> = callbackFlow {
        val listener = userCollection(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val ingredients = snapshot?.documents?.mapNotNull { doc ->
                    Ingredient(
                        id = doc.id,
                        userId = userId,
                        name = doc.getString("name") ?: return@mapNotNull null,
                        quantity = doc.getDouble("quantity") ?: 0.0,
                        unit = doc.getString("unit") ?: "",
                        registrationDate = doc.getLong("registrationDate") ?: System.currentTimeMillis(),
                        expiryDate = doc.getLong("expiryDate")
                    )
                } ?: emptyList()
                trySend(ingredients)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addIngredient(ingredient: Ingredient) {
        val data = mapOf(
            "name" to ingredient.name,
            "quantity" to ingredient.quantity,
            "unit" to ingredient.unit,
            "registrationDate" to ingredient.registrationDate,
            "expiryDate" to ingredient.expiryDate
        )
        if (ingredient.id.isBlank()) {
            userCollection(ingredient.userId).add(data).await()
        } else {
            userCollection(ingredient.userId).document(ingredient.id).set(data).await()
        }
    }

    override suspend fun deleteIngredient(ingredient: Ingredient) {
        userCollection(ingredient.userId).document(ingredient.id).delete().await()
    }

    override suspend fun clearPantry(userId: String) {
        val batch = firestore.batch()
        userCollection(userId).get().await().documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }

    private fun userCollection(userId: String) =
        firestore.collection(FirestorePaths.USERS)
            .document(userId)
            .collection(FirestorePaths.INGREDIENTS)
}
