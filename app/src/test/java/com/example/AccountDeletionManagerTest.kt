package com.example

import com.example.security.AccountDeletionBackend
import com.example.security.AccountDeletionManager
import com.example.security.AccountDeletionResult
import com.example.security.AuthDeleteOutcome
import com.example.security.ReauthOutcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDeletionManagerTest {

    private class FakeDeletionBackend(
        var uid: String? = "user_alpha",
        var lastSignInMs: Long? = 1_000_000L,
        var docsByCollection: MutableMap<String, MutableList<String>> = mutableMapOf(
            "savingsGoals" to mutableListOf("goal1", "goal2"),
            "currencyConversions" to mutableListOf("fx1"),
            "reminders" to mutableListOf("rem1", "rem2", "rem3")
        ),
        var hasProfileDoc: Boolean = true,
        var reauthResult: ReauthOutcome = ReauthOutcome.Success,
        var authDeleteSequence: MutableList<AuthDeleteOutcome> = mutableListOf(AuthDeleteOutcome.Success),
        var firestoreFailureOnCollection: String? = null
    ) : AccountDeletionBackend {
        val operationLog = mutableListOf<String>()
        val deletedSubcollections = mutableListOf<String>()
        var reauthCalls = 0
        var authDeleteCalls = 0
        var clearSessionCalls = 0

        override fun currentUid(): String? = uid

        override fun lastSignInTimestampMs(): Long? = lastSignInMs

        override suspend fun reauthenticateWithGoogle(): ReauthOutcome {
            reauthCalls++
            operationLog.add("reauthenticate")
            return reauthResult
        }

        override suspend fun deleteUserOwnedFirestoreData(uid: String): Int {
            var count = 0
            for (sub in AccountDeletionManager.USER_OWNED_SUBCOLLECTIONS) {
                if (firestoreFailureOnCollection == sub) {
                    throw IllegalStateException("PERMISSION_DENIED on users/$uid/$sub")
                }
                val docs = docsByCollection[sub].orEmpty()
                deletedSubcollections.add("users/$uid/$sub")
                operationLog.add("delete_subcollection:$uid/$sub(${docs.size})")
                count += docs.size
                docsByCollection[sub] = mutableListOf()
            }
            if (hasProfileDoc) {
                operationLog.add("delete_profile:$uid")
                hasProfileDoc = false
                count += 1
            }
            return count
        }

        override suspend fun deleteAuthAccount(): AuthDeleteOutcome {
            authDeleteCalls++
            operationLog.add("delete_auth")
            val outcome = if (authDeleteSequence.isNotEmpty()) {
                authDeleteSequence.removeAt(0)
            } else {
                AuthDeleteOutcome.Success
            }
            if (outcome is AuthDeleteOutcome.Success) {
                uid = null
            }
            return outcome
        }

        override suspend fun clearSessionState() {
            clearSessionCalls++
            operationLog.add("clear_session")
        }
    }

    @Test
    fun `deletes all user-owned Firestore collections before Firebase Auth account deletion`() = runBlocking {
        val backend = FakeDeletionBackend(lastSignInMs = 1_000_000L)

        val result = AccountDeletionManager.deleteAccountAndCloudData(
            backend = backend,
            nowEpochMs = 1_030_000L
        )

        assertTrue(result is AccountDeletionResult.Success)
        val success = result as AccountDeletionResult.Success
        assertEquals("user_alpha", success.deletedUserId)
        assertEquals(7, success.deletedDocumentCount) // 2 goals + 1 fx + 3 reminders + 1 profile doc

        assertEquals(
            listOf(
                "users/user_alpha/savingsGoals",
                "users/user_alpha/currencyConversions",
                "users/user_alpha/reminders"
            ),
            backend.deletedSubcollections
        )
        assertFalse(backend.hasProfileDoc)
        assertEquals(1, backend.authDeleteCalls)
        assertEquals(1, backend.clearSessionCalls)

        val profileIdx = backend.operationLog.indexOf("delete_profile:user_alpha")
        val authIdx = backend.operationLog.indexOf("delete_auth")
        val clearIdx = backend.operationLog.indexOf("clear_session")
        assertTrue(profileIdx in 0 until authIdx)
        assertTrue(authIdx < clearIdx)
    }

    @Test
    fun `stale session requires Google reauthentication before touching Firestore or Auth`() = runBlocking {
        val backend = FakeDeletionBackend(
            lastSignInMs = 1_000_000L,
            reauthResult = ReauthOutcome.Cancelled
        )

        val result = AccountDeletionManager.deleteAccountAndCloudData(
            backend = backend,
            nowEpochMs = 1_600_000L // > 4 min stale window
        )

        assertTrue(result is AccountDeletionResult.Cancelled)
        assertEquals(1, backend.reauthCalls)
        assertEquals(0, backend.deletedSubcollections.size)
        assertTrue(backend.hasProfileDoc)
        assertEquals(0, backend.authDeleteCalls)
    }

    @Test
    fun `server RecentLoginRequired retries auth delete after Google reauthentication`() = runBlocking {
        val backend = FakeDeletionBackend(
            lastSignInMs = 1_000_000L,
            reauthResult = ReauthOutcome.Success,
            authDeleteSequence = mutableListOf(
                AuthDeleteOutcome.RecentLoginRequired,
                AuthDeleteOutcome.Success
            )
        )

        val result = AccountDeletionManager.deleteAccountAndCloudData(
            backend = backend,
            nowEpochMs = 1_010_000L
        )

        assertTrue(result is AccountDeletionResult.Success)
        assertEquals(1, backend.reauthCalls)
        assertEquals(2, backend.authDeleteCalls)
        assertEquals(1, backend.clearSessionCalls)
    }

    @Test
    fun `firestore permission failure aborts before deleting Firebase Auth account`() = runBlocking {
        val backend = FakeDeletionBackend(
            lastSignInMs = 1_000_000L,
            firestoreFailureOnCollection = "reminders"
        )

        val result = AccountDeletionManager.deleteAccountAndCloudData(
            backend = backend,
            nowEpochMs = 1_010_000L
        )

        assertTrue(result is AccountDeletionResult.Failure)
        val failure = result as AccountDeletionResult.Failure
        assertTrue(failure.message.contains("reminders"))
        assertEquals(0, backend.authDeleteCalls)
        assertEquals("user_alpha", backend.uid)
    }

    @Test
    fun `unauthenticated user fails gracefully without side effects`() = runBlocking {
        val backend = FakeDeletionBackend(uid = null)

        val result = AccountDeletionManager.deleteAccountAndCloudData(
            backend = backend,
            nowEpochMs = 1_010_000L
        )

        assertTrue(result is AccountDeletionResult.Failure)
        assertEquals(0, backend.deletedSubcollections.size)
        assertEquals(0, backend.authDeleteCalls)
    }
}
