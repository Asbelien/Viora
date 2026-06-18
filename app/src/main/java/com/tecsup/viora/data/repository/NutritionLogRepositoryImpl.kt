package com.tecsup.viora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.tecsup.viora.data.firestore.FirestorePaths
import com.tecsup.viora.domain.model.NutritionLog
import com.tecsup.viora.domain.repository.NutritionLogRepository
import com.tecsup.viora.util.DateUtils
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NutritionLogRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : NutritionLogRepository {

    override fun getLogsForDate(userId: String, date: Long): Flow<List<NutritionLog>> = callbackFlow {
        val normalized = DateUtils.normalizeDate(date)
        val listener = userCollection(userId)
            .whereEqualTo("date", normalized)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents?.mapNotNull { it.toLog(userId) } ?: emptyList()
                trySend(logs)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun logMeal(log: NutritionLog) {
        userCollection(log.userId).document(log.id).set(
            mapOf(
                "date" to DateUtils.normalizeDate(log.date),
                "mealType" to log.mealType,
                "mealName" to log.mealName,
                "calories" to log.calories,
                "proteins" to log.proteins,
                "fats" to log.fats,
                "carbs" to log.carbs,
                "source" to log.source,
                "completedAt" to log.completedAt
            )
        ).await()
    }

    override suspend fun calculateStreakDays(userId: String): Int {
        val snapshot = userCollection(userId)
            .orderBy("date", Query.Direction.DESCENDING)
            .limit(30)
            .get()
            .await()

        val datesWithMeals = snapshot.documents
            .mapNotNull { it.getLong("date") }
            .distinct()
            .sortedDescending()

        if (datesWithMeals.isEmpty()) return 0

        var streak = 0
        var checkDate = DateUtils.today()

        for (date in datesWithMeals) {
            if (date == checkDate) {
                streak++
                checkDate = DateUtils.addDays(checkDate, -1)
            } else if (date < checkDate) {
                break
            }
        }
        return streak
    }

    override suspend fun getDailyTotalsSince(userId: String, startDate: Long): Map<Long, Int> {
        val snapshot = userCollection(userId)
            .whereGreaterThanOrEqualTo("date", DateUtils.normalizeDate(startDate))
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { doc ->
                val date = doc.getLong("date") ?: return@mapNotNull null
                val calories = doc.getLong("calories")?.toInt() ?: 0
                date to calories
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, values) -> values.sum() }
    }

    override suspend fun getRecentLogs(userId: String, limit: Int): List<NutritionLog> {
        val snapshot = userCollection(userId)
            .orderBy("completedAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .await()

        return snapshot.documents.mapNotNull { it.toLog(userId) }
    }

    override suspend fun countAdherenceSince(
        userId: String,
        startDate: Long,
        targetCalories: Int,
        goal: String
    ): Pair<Int, Int> {
        if (targetCalories <= 0) return 0 to 0

        val snapshot = userCollection(userId)
            .whereGreaterThanOrEqualTo("date", DateUtils.normalizeDate(startDate))
            .get()
            .await()

        val dailyTotals = snapshot.documents
            .mapNotNull { doc ->
                val date = doc.getLong("date") ?: return@mapNotNull null
                val calories = doc.getLong("calories")?.toInt() ?: 0
                date to calories
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, values) -> values.sum() }

        if (dailyTotals.isEmpty()) return 0 to 0

        val daysLogged = dailyTotals.size
        val daysOnTarget = dailyTotals.values.count { total ->
            when (goal) {
                "Bajar peso" -> total <= targetCalories + 150
                "Ganar masa muscular" -> total >= targetCalories - 150
                else -> kotlin.math.abs(total - targetCalories) <= 150
            }
        }
        return daysOnTarget to daysLogged
    }

    private fun userCollection(userId: String) =
        firestore.collection(FirestorePaths.USERS)
            .document(userId)
            .collection(FirestorePaths.NUTRITION_LOGS)

    private fun com.google.firebase.firestore.DocumentSnapshot.toLog(userId: String): NutritionLog? {
        val mealType = getString("mealType") ?: return null
        return NutritionLog(
            id = id,
            userId = userId,
            date = getLong("date") ?: 0,
            mealType = mealType,
            mealName = getString("mealName") ?: "",
            calories = getLong("calories")?.toInt() ?: 0,
            proteins = getLong("proteins")?.toInt() ?: 0,
            fats = getLong("fats")?.toInt() ?: 0,
            carbs = getLong("carbs")?.toInt() ?: 0,
            source = getString("source") ?: "ai_plan",
            completedAt = getLong("completedAt") ?: 0
        )
    }
}
