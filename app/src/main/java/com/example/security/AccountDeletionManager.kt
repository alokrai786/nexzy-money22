package com.example.security

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AccountDeletionResult {
    data class Success(
        val deletedUserId: String,
        val deletedDocumentCount: Int
    ) : AccountDeletionResult

    data class ReauthenticationRequired(
        val message: String
    ) : AccountDeletionResult

    data class Cancelled(
        val message: String
    ) : AccountDeletionResult

    data class Failure(
        val message: String
    ) : AccountDeletionResult
}

internal interface AccountDeletionBackend {
    fun currentUid(): String?
    fun lastSignInTimestampMs(): Long?
    suspend fun reauthenticateWithGoogle(): ReauthOutcome
    suspend fun deleteUserOwnedFirestoreData(uid: String): Int
    suspend fun deleteAuthAccount(): AuthDeleteOutcome
    suspend fun clearSessionState()
}

internal sealed interface ReauthOutcome {
    data object Success : ReauthOutcome
    data object Cancelled : ReauthOutcome
    data class Failed(val message: String) : ReauthOutcome
}

internal sealed interface AuthDeleteOutcome {
    data object Success : AuthDeleteOutcome
    data object RecentLoginRequired : AuthDeleteOutcome
    data class Failed(val message: String) : AuthDeleteOutcome
}

internal class FirebaseAccountDeletionBackend(
    private val context: Context,
    private val activity: Activity?
) : AccountDeletionBackend {

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private fun namedFirestore(): FirebaseFirestore {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    override fun currentUid(): String? = auth.currentUser?.uid

    override fun lastSignInTimestampMs(): Long? = auth.currentUser?.metadata?.lastSignInTimestamp

    override suspend fun reauthenticateWithGoogle(): ReauthOutcome {
        val user = auth.currentUser ?: return ReauthOutcome.Failed("No active signed-in user.")
        val currentActivity = activity
            ?: return ReauthOutcome.Failed("An active screen is required to reauthenticate with Google.")

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            return ReauthOutcome.Failed("Google Sign-In configuration missing: default_web_client_id not found.")
        }

        return try {
            val credentialManager = CredentialManager.create(context)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val result = credentialManager.getCredential(currentActivity, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                user.reauthenticate(authCredential).await()
                ReauthOutcome.Success
            } else {
                ReauthOutcome.Failed("Unexpected credential type received during reauthentication.")
            }
        } catch (e: GetCredentialCancellationException) {
            ReauthOutcome.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google reauthentication failed", e)
            ReauthOutcome.Failed(e.localizedMessage ?: "Google reauthentication failed.")
        }
    }

    override suspend fun deleteUserOwnedFirestoreData(uid: String): Int = withContext(Dispatchers.IO) {
        val firestore = namedFirestore()
        val userDocRef = firestore.collection(AccountDeletionManager.COLLECTION_USERS).document(uid)
        var deletedCount = 0

        for (subcollection in AccountDeletionManager.USER_OWNED_SUBCOLLECTIONS) {
            deletedCount += deleteSubcollectionDocuments(
                firestore = firestore,
                uid = uid,
                subcollection = subcollection
            )
        }

        val userSnapshot = userDocRef.get().await()
        if (userSnapshot.exists()) {
            userDocRef.delete().await()
            deletedCount += 1
        }
        deletedCount
    }

    private suspend fun deleteSubcollectionDocuments(
        firestore: FirebaseFirestore,
        uid: String,
        subcollection: String
    ): Int {
        var totalDeleted = 0
        val collectionRef = firestore.collection(AccountDeletionManager.COLLECTION_USERS)
            .document(uid)
            .collection(subcollection)

        while (true) {
            val snapshot = collectionRef.limit(FIRESTORE_BATCH_LIMIT).get().await()
            if (snapshot.isEmpty) break

            val batch = firestore.batch()
            for (doc in snapshot.documents) {
                batch.delete(doc.reference)
            }
            batch.commit().await()
            totalDeleted += snapshot.size()

            if (snapshot.size() < FIRESTORE_BATCH_LIMIT) break
        }
        return totalDeleted
    }

    override suspend fun deleteAuthAccount(): AuthDeleteOutcome {
        val user = auth.currentUser ?: return AuthDeleteOutcome.Failed("No active signed-in user.")
        return try {
            user.delete().await()
            AuthDeleteOutcome.Success
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            AuthDeleteOutcome.RecentLoginRequired
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Auth account deletion failed", e)
            AuthDeleteOutcome.Failed(e.localizedMessage ?: "Failed to delete Firebase Authentication account.")
        }
    }

    override suspend fun clearSessionState() {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state after deletion: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    companion object {
        private const val TAG = "AccountDeletionManager"
        private const val FIRESTORE_BATCH_LIMIT = 450L
    }
}

data class LocalDataDeletionReport(
    val clearedRoomTables: Int,
    val clearedPreferencesCount: Int,
    val deletedCacheFilesCount: Int
)

sealed interface CompleteDataDeletionResult {
    data class Success(
        val localReport: LocalDataDeletionReport,
        val cloudAccountDeleted: Boolean,
        val cloudDeletedDocumentCount: Int
    ) : CompleteDataDeletionResult

    data class CloudActionRequired(
        val reason: AccountDeletionResult
    ) : CompleteDataDeletionResult
}

/**
 * Deletes the currently signed-in user's owned Firestore cloud records and Firebase Authentication account,
 * and supports full local on-device data erasure ("Delete My Data").
 *
 * Cloud deletion is strictly scoped to:
 * - /users/{uid}/savingsGoals
 * - /users/{uid}/currencyConversions
 * - /users/{uid}/reminders
 * - /users/{uid}
 *
 * Shared/public data and any other user's documents are never accessed or modified.
 */
object AccountDeletionManager {
    private const val TAG = "AccountDeletionManager"
    const val COLLECTION_USERS = "users"
    val USER_OWNED_SUBCOLLECTIONS = listOf(
        "savingsGoals",
        "currencyConversions",
        "reminders"
    )
    private val LOCAL_PREFERENCE_FILES = listOf(
        "nexzy_money_emi_reminders",
        "nexzy_money_favorites_prefs",
        "nexzy_money_savings_goals",
        "nexzy_ai_token_prefs",
        "nexzy_security_prefs",
        "nexzy_theme_preferences",
        "oem_battery_guide_prefs"
    )
    private const val FRESH_LOGIN_WINDOW_MS = 4 * 60_000L

    suspend fun deleteAllLocalData(context: Context): LocalDataDeletionReport = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        var clearedTables = 0

        // 1. Wipe all user-authored Room tables (keep statutory reference rules & exchange-rate cache intact)
        runCatching {
            val db = com.example.data.local.AppDatabase.getInstance(appContext)
            val existingReminders = runCatching { db.reminderDao().getAllReminders() }.getOrDefault(emptyList())
            existingReminders.forEach { reminder ->
                runCatching { com.example.utils.ReminderScheduler.cancelInexactAlarm(appContext, reminder.id) }
            }
            db.historyDao().clearAllHistory()
            clearedTables++
            db.savedCalculationPlanDao().deleteAllPlans()
            clearedTables++
            db.reminderDao().deleteAll()
            clearedTables++
            db.goalContributionDao().clearAllContributions()
            clearedTables++
            db.savingsGoalDao().clearAllGoals()
            clearedTables++
            db.currencyConversionDao().clearAllConversions()
            clearedTables++
            db.aiFeedbackDao().clearAllFeedback()
            clearedTables++
        }.onFailure { err ->
            runCatching { Log.e(TAG, "Error clearing local Room tables", err) }
        }

        // 2. Clear all local user SharedPreferences
        var clearedPrefs = 0
        for (prefName in LOCAL_PREFERENCE_FILES) {
            runCatching {
                appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
                clearedPrefs++
            }
        }

        // 3. Delete cached share PDFs/images generated in cacheDir
        var deletedCacheFiles = 0
        runCatching {
            val shareDirs = listOf(
                java.io.File(appContext.cacheDir, "shared_pdfs"),
                java.io.File(appContext.cacheDir, "shared_cards"),
                java.io.File(appContext.cacheDir, "shared_images")
            )
            shareDirs.filter { it.exists() }.forEach { dir ->
                dir.listFiles()?.forEach { file ->
                    if (file.delete()) deletedCacheFiles++
                }
            }
            appContext.cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".pdf") || file.name.endsWith(".png"))) {
                    if (file.delete()) deletedCacheFiles++
                }
            }
        }

        LocalDataDeletionReport(
            clearedRoomTables = clearedTables,
            clearedPreferencesCount = clearedPrefs,
            deletedCacheFilesCount = deletedCacheFiles
        )
    }

    suspend fun deleteAllLocalAndCloudData(
        context: Context,
        activity: Activity?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): CompleteDataDeletionResult {
        val signedIn = runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
        if (signedIn) {
            when (val cloudResult = deleteAccountAndCloudData(context, activity, nowEpochMs)) {
                is AccountDeletionResult.Success -> {
                    val localReport = deleteAllLocalData(context)
                    return CompleteDataDeletionResult.Success(
                        localReport = localReport,
                        cloudAccountDeleted = true,
                        cloudDeletedDocumentCount = cloudResult.deletedDocumentCount
                    )
                }
                else -> {
                    return CompleteDataDeletionResult.CloudActionRequired(cloudResult)
                }
            }
        } else {
            val localReport = deleteAllLocalData(context)
            return CompleteDataDeletionResult.Success(
                localReport = localReport,
                cloudAccountDeleted = false,
                cloudDeletedDocumentCount = 0
            )
        }
    }

    suspend fun deleteAccountAndCloudData(
        context: Context,
        activity: Activity?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): AccountDeletionResult {
        return deleteAccountAndCloudData(
            backend = FirebaseAccountDeletionBackend(context, activity),
            nowEpochMs = nowEpochMs
        )
    }

    internal suspend fun deleteAccountAndCloudData(
        backend: AccountDeletionBackend,
        nowEpochMs: Long = System.currentTimeMillis()
    ): AccountDeletionResult {
        val uid = backend.currentUid()
            ?: return AccountDeletionResult.Failure("No signed-in Google account found.")

        // Proactively confirm recent authentication before deleting cloud data if session is stale.
        val lastSignIn = backend.lastSignInTimestampMs()
        if (lastSignIn != null && lastSignIn > 0L && (nowEpochMs - lastSignIn) > FRESH_LOGIN_WINDOW_MS) {
            when (val reauth = backend.reauthenticateWithGoogle()) {
                is ReauthOutcome.Success -> Unit
                is ReauthOutcome.Cancelled -> {
                    return AccountDeletionResult.Cancelled(
                        "Reauthentication cancelled. Your account and cloud data were not deleted."
                    )
                }
                is ReauthOutcome.Failed -> {
                    return AccountDeletionResult.ReauthenticationRequired(
                        "Please sign in again to verify your identity before deleting your account (${reauth.message})."
                    )
                }
            }
        }

        // Delete user-owned Firestore documents BEFORE deleting the Firebase Auth user so owner rules remain satisfied.
        val deletedDocsCount = try {
            backend.deleteUserOwnedFirestoreData(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { Log.e(TAG, "Failed deleting user-owned Firestore records for uid=$uid", e) }
            return AccountDeletionResult.Failure(
                "Unable to remove all cloud-synced records (${e.localizedMessage ?: "Firestore deletion error"}). " +
                    "Account deletion was aborted so no orphaned cloud data remains."
            )
        }

        // Delete Firebase Authentication user; handle recent-login requirement if server enforces stricter freshness.
        return when (val authResult = backend.deleteAuthAccount()) {
            is AuthDeleteOutcome.Success -> {
                backend.clearSessionState()
                AccountDeletionResult.Success(
                    deletedUserId = uid,
                    deletedDocumentCount = deletedDocsCount
                )
            }
            is AuthDeleteOutcome.RecentLoginRequired -> {
                when (val reauth = backend.reauthenticateWithGoogle()) {
                    is ReauthOutcome.Success -> {
                        when (val retryAuth = backend.deleteAuthAccount()) {
                            is AuthDeleteOutcome.Success -> {
                                backend.clearSessionState()
                                AccountDeletionResult.Success(
                                    deletedUserId = uid,
                                    deletedDocumentCount = deletedDocsCount
                                )
                            }
                            is AuthDeleteOutcome.RecentLoginRequired -> {
                                AccountDeletionResult.ReauthenticationRequired(
                                    "Recent Google sign-in is required to complete account deletion. Please sign in and retry."
                                )
                            }
                            is AuthDeleteOutcome.Failed -> {
                                AccountDeletionResult.Failure(retryAuth.message)
                            }
                        }
                    }
                    is ReauthOutcome.Cancelled -> {
                        AccountDeletionResult.Cancelled(
                            "Reauthentication cancelled. Please retry account deletion when ready."
                        )
                    }
                    is ReauthOutcome.Failed -> {
                        AccountDeletionResult.ReauthenticationRequired(reauth.message)
                    }
                }
            }
            is AuthDeleteOutcome.Failed -> {
                AccountDeletionResult.Failure(authResult.message)
            }
        }
    }
}
