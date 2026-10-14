package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.GoalCategory
import com.example.model.SavingsGoal
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository for user savings goals.
 * Uses named database ID from firebase_applet_config.xml and scopes data to users/{userId}/savingsGoals.
 */
class FirebaseSavingsGoalRepository(
    private val firestore: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = FirebaseAuth.getInstance()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    /**
     * Real-time stream of user savings goals from cloud Firestore.
     */
    fun observeUserGoals(): Flow<List<SavingsGoal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/savingsGoals"
        val collectionRef = firestore.collection("users").document(uid).collection("savingsGoals")

        val goalsFlow = collectionRef.snapshots().map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                val id = doc.getString("id") ?: doc.id
                val name = doc.getString("name") ?: return@mapNotNull null
                val categoryStr = doc.getString("category") ?: GoalCategory.CUSTOM.name
                val category = try {
                    GoalCategory.valueOf(categoryStr)
                } catch (e: Exception) {
                    GoalCategory.CUSTOM
                }
                val targetAmount = doc.getDouble("targetAmount") ?: 0.0
                val currentSaved = doc.getDouble("currentSaved") ?: 0.0
                val monthlySavingsRate = doc.getDouble("monthlySavingsRate") ?: 0.0
                val targetDeadline = doc.getString("targetDeadline")

                SavingsGoal(
                    id = id,
                    name = name,
                    category = category,
                    targetAmount = targetAmount,
                    currentSaved = currentSaved,
                    monthlySavingsRate = monthlySavingsRate,
                    targetDeadline = targetDeadline
                )
            }
        }.catch { exception ->
            if (exception is Exception) {
                handleFirestoreError(exception, OperationType.LIST, path)
            }
            throw exception
        }

        emitAll(goalsFlow)
    }

    /**
     * Save or update a goal in Firestore.
     */
    suspend fun syncGoalToCloud(goal: SavingsGoal) {
        val uid = requireUserId()
        val path = "users/$uid/savingsGoals/${goal.id}"
        val docRef = firestore.collection("users").document(uid).collection("savingsGoals").document(goal.id)

        val payload = hashMapOf<String, Any>(
            "id" to goal.id,
            "name" to goal.name,
            "category" to goal.category.name,
            "targetAmount" to goal.targetAmount,
            "currentSaved" to goal.currentSaved,
            "monthlySavingsRate" to goal.monthlySavingsRate,
            "isCompleted" to goal.isCompleted,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (goal.targetDeadline != null) {
            payload["targetDeadline"] = goal.targetDeadline
        }

        try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    /**
     * Delete a goal from Firestore.
     */
    suspend fun deleteGoalFromCloud(goalId: String) {
        val uid = requireUserId()
        val path = "users/$uid/savingsGoals/$goalId"
        val docRef = firestore.collection("users").document(uid).collection("savingsGoals").document(goalId)

        try {
            docRef.delete().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }
}
