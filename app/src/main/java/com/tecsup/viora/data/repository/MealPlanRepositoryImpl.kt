package com.tecsup.viora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.tecsup.viora.data.firestore.FirestorePaths
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.util.DateUtils
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MealPlanRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : MealPlanRepository {

    override fun getMealPlanByDate(userId: String, date: Long): Flow<List<MealPlan>> = callbackFlow {
        val normalized = DateUtils.normalizeDate(date)
        val listener = userCollection(userId)
            .whereEqualTo("date", normalized)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val meals = snapshot?.documents?.mapNotNull { doc -> doc.toMealPlan(userId, normalized) }
                    ?: emptyList()
                trySend(meals)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addMeal(mealPlan: MealPlan) {
        userCollection(mealPlan.userId).document(mealPlan.id).set(mealPlan.toMap()).await()
    }

    override suspend fun removeMeal(userId: String, date: Long, mealType: String) {
        val normalized = DateUtils.normalizeDate(date)
        val snapshot = userCollection(userId)
            .whereEqualTo("date", normalized)
            .whereEqualTo("mealType", mealType)
            .get()
            .await()
        val batch = firestore.batch()
        snapshot.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }

    override suspend fun replaceDayPlan(userId: String, date: Long, meals: List<MealPlan>) {
        val normalized = DateUtils.normalizeDate(date)
        val existing = userCollection(userId).whereEqualTo("date", normalized).get().await()
        val batch = firestore.batch()
        existing.documents.forEach { batch.delete(it.reference) }
        meals.forEach { meal ->
            val ref = userCollection(userId).document(meal.id)
            batch.set(ref, meal.copy(date = normalized).toMap())
        }
        batch.commit().await()
    }

    override suspend fun replaceWeekPlan(userId: String, weekStart: Long, meals: List<MealPlan>) {
        val start = DateUtils.normalizeDate(weekStart)
        val end = DateUtils.weekEnd(start)
        val existing = userCollection(userId)
            .whereGreaterThanOrEqualTo("date", start)
            .whereLessThanOrEqualTo("date", end)
            .get()
            .await()
        val batch = firestore.batch()
        existing.documents.forEach { batch.delete(it.reference) }
        meals.forEach { meal ->
            val ref = userCollection(userId).document(meal.id)
            batch.set(ref, meal.copy(date = DateUtils.normalizeDate(meal.date)).toMap())
        }
        batch.commit().await()
    }

    override suspend fun markMealCompleted(userId: String, date: Long, mealType: String, completed: Boolean) {
        val normalized = DateUtils.normalizeDate(date)
        val snapshot = userCollection(userId)
            .whereEqualTo("date", normalized)
            .whereEqualTo("mealType", mealType)
            .get()
            .await()
        val batch = firestore.batch()
        snapshot.documents.forEach { doc ->
            batch.update(doc.reference, "completed", completed)
        }
        batch.commit().await()
    }

    private fun userCollection(userId: String) =
        firestore.collection(FirestorePaths.USERS)
            .document(userId)
            .collection(FirestorePaths.MEAL_PLANS)

    private fun com.google.firebase.firestore.DocumentSnapshot.toMealPlan(userId: String, date: Long): MealPlan? {
        val mealType = getString("mealType") ?: return null
        return MealPlan(
            id = id,
            userId = userId,
            date = getLong("date") ?: date,
            mealType = mealType,
            recipeId = getString("recipeId") ?: "",
            recipeName = getString("recipeName") ?: "",
            spoonacularId = getLong("spoonacularId")?.toInt(),
            imageUrl = getString("imageUrl"),
            calories = getLong("calories")?.toInt() ?: 0,
            proteins = getLong("proteins")?.toInt() ?: 0,
            fats = getLong("fats")?.toInt() ?: 0,
            carbs = getLong("carbs")?.toInt() ?: 0,
            instructions = getString("instructions") ?: "",
            completed = getBoolean("completed") ?: false,
            source = getString("source") ?: "ai_plan"
        )
    }

    private fun MealPlan.toMap() = mapOf(
        "date" to date,
        "mealType" to mealType,
        "recipeId" to recipeId,
        "recipeName" to recipeName,
        "spoonacularId" to spoonacularId,
        "imageUrl" to imageUrl,
        "calories" to calories,
        "proteins" to proteins,
        "fats" to fats,
        "carbs" to carbs,
        "instructions" to instructions,
        "completed" to completed,
        "source" to source
    )
}
