package com.tecsup.viora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.tecsup.viora.data.firestore.FirestorePaths
import com.tecsup.viora.domain.model.Recipe
import com.tecsup.viora.domain.repository.RecipeRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecipeRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : RecipeRepository {

    override fun getAllRecipes(userId: String): Flow<List<Recipe>> = callbackFlow {
        val listener = userCollection(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val recipes = snapshot?.documents?.mapNotNull { it.toRecipe() } ?: emptyList()
                trySend(recipes)
            }
        awaitClose { listener.remove() }
    }

    override fun getFavoriteRecipes(userId: String): Flow<List<Recipe>> = callbackFlow {
        val listener = userCollection(userId)
            .whereEqualTo("isFavorite", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val recipes = snapshot?.documents?.mapNotNull { it.toRecipe() } ?: emptyList()
                trySend(recipes)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addRecipe(userId: String, recipe: Recipe) {
        val data = recipe.toMap()
        if (recipe.id.isBlank()) {
            userCollection(userId).add(data).await()
        } else {
            userCollection(userId).document(recipe.id).set(data).await()
        }
    }

    override suspend fun deleteRecipe(userId: String, recipe: Recipe) {
        userCollection(userId).document(recipe.id).delete().await()
    }

    override suspend fun updateRecipe(userId: String, recipe: Recipe) {
        userCollection(userId).document(recipe.id).set(recipe.toMap()).await()
    }

    private fun userCollection(userId: String) =
        firestore.collection(FirestorePaths.USERS)
            .document(userId)
            .collection(FirestorePaths.RECIPES)

    private fun com.google.firebase.firestore.DocumentSnapshot.toRecipe(): Recipe? {
        return Recipe(
            id = id,
            name = getString("name") ?: return null,
            description = getString("description") ?: "",
            category = getString("category") ?: "",
            calories = getLong("calories")?.toInt() ?: 0,
            proteins = getLong("proteins")?.toInt() ?: 0,
            fats = getLong("fats")?.toInt() ?: 0,
            carbs = getLong("carbs")?.toInt() ?: 0,
            instructions = getString("instructions") ?: "",
            isFavorite = getBoolean("isFavorite") ?: false,
            imageUrl = getString("imageUrl"),
            spoonacularId = getLong("spoonacularId")?.toInt(),
            readyInMinutes = getLong("readyInMinutes")?.toInt()
        )
    }

    private fun Recipe.toMap() = mapOf(
        "name" to name,
        "description" to description,
        "category" to category,
        "calories" to calories,
        "proteins" to proteins,
        "fats" to fats,
        "carbs" to carbs,
        "instructions" to instructions,
        "isFavorite" to isFavorite,
        "imageUrl" to imageUrl,
        "spoonacularId" to spoonacularId,
        "readyInMinutes" to readyInMinutes
    )
}
