package com.tecsup.viora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.tecsup.viora.data.firestore.FirestorePaths
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.repository.NutritionRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NutritionRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : NutritionRepository {

    override fun getProfile(userId: String): Flow<NutritionProfile?> = callbackFlow {
        val listener = profileDoc(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val profile = snapshot?.takeIf { it.exists() }?.let { doc ->
                    NutritionProfile(
                        id = doc.id,
                        userId = userId,
                        age = doc.getLong("age")?.toInt() ?: 0,
                        gender = doc.getString("gender") ?: "",
                        weight = doc.getDouble("weight")?.toFloat() ?: 0f,
                        height = doc.getDouble("height")?.toFloat() ?: 0f,
                        activityLevel = doc.getString("activityLevel") ?: "",
                        goal = doc.getString("goal") ?: "",
                        targetCalories = doc.getLong("targetCalories")?.toInt() ?: 0,
                        targetProteins = doc.getLong("targetProteins")?.toInt() ?: 0,
                        targetFats = doc.getLong("targetFats")?.toInt() ?: 0,
                        targetCarbs = doc.getLong("targetCarbs")?.toInt() ?: 0,
                        targetWeightKg = doc.getDouble("targetWeightKg")?.toFloat() ?: 0f,
                        deadlineType = doc.getString("deadlineType") ?: "MONTHS",
                        targetMonths = doc.getLong("targetMonths")?.toInt() ?: 0,
                        targetDateMillis = doc.getLong("targetDateMillis") ?: 0L,
                        goalStartDateMillis = doc.getLong("goalStartDateMillis") ?: 0L,
                        weeklyWeightChangeKg = doc.getDouble("weeklyWeightChangeKg")?.toFloat() ?: 0f,
                        tdee = doc.getLong("tdee")?.toInt() ?: 0
                    )
                }
                trySend(profile)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun saveProfile(profile: NutritionProfile) {
        profileDoc(profile.userId).set(
            mapOf(
                "age" to profile.age,
                "gender" to profile.gender,
                "weight" to profile.weight,
                "height" to profile.height,
                "activityLevel" to profile.activityLevel,
                "goal" to profile.goal,
                "targetCalories" to profile.targetCalories,
                "targetProteins" to profile.targetProteins,
                "targetFats" to profile.targetFats,
                "targetCarbs" to profile.targetCarbs,
                "targetWeightKg" to profile.targetWeightKg,
                "deadlineType" to profile.deadlineType,
                "targetMonths" to profile.targetMonths,
                "targetDateMillis" to profile.targetDateMillis,
                "goalStartDateMillis" to profile.goalStartDateMillis,
                "weeklyWeightChangeKg" to profile.weeklyWeightChangeKg,
                "tdee" to profile.tdee
            )
        ).await()
    }

    private fun profileDoc(userId: String) =
        firestore.collection(FirestorePaths.USERS)
            .document(userId)
            .collection(FirestorePaths.NUTRITION_PROFILE)
            .document(FirestorePaths.PROFILE_DOC)
}
