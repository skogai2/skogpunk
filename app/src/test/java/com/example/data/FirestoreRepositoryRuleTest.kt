package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.google.common.truth.Truth.assertThat
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.UUID

class FirestoreRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun userProfile_authenticatedUser_canWriteAndReadOwnProfile() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val docRef = firestore.collection("users").document(uid)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            val payload = mapOf(
                "userId" to uid,
                "handle" to "ALICE_ROOT",
                "lifetimeXp" to 500,
                "contractsCompleted" to 2,
                "solvedQuestIds" to listOf("first-boot"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        }

        val snapshot = withTimeout(DEFAULT_TIMEOUT_MS) { docRef.get().await() }
        assertThat(snapshot.exists()).isTrue()
        assertThat(snapshot.getString("handle")).isEqualTo("ALICE_ROOT")
    }

    @Test
    fun userProfile_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceDoc = firestore.collection("users").document(aliceUid)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceDoc.set(
                mapOf(
                    "userId" to aliceUid,
                    "handle" to "ALICE",
                    "lifetimeXp" to 100,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        signInTestUser(BOB_EMAIL)
        val exception = assertThrows(Exception::class.java) {
            runBlocking {
                withTimeout(DEFAULT_TIMEOUT_MS) {
                    aliceDoc.get().await()
                }
            }
        }
        val firestoreEx = checkNotNull(exception.unwrapFirestoreException()) {
            "Expected FirebaseFirestoreException but got $exception"
        }
        assertThat(firestoreEx.code).isEqualTo(FirebaseFirestoreException.Code.PERMISSION_DENIED)
    }

    @Test
    fun customQuest_authenticatedUser_canCreateAndList() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val questId = "mod_${UUID.randomUUID().toString().take(8)}"
        val docRef = firestore.collection("users").document(uid).collection("custom_quests").document(questId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "questId" to questId,
                    "title" to "Overclock Relay",
                    "cabinetId" to "sudo-hero",
                    "description" to "Custom test mod",
                    "author" to "Alice",
                    "rawScript" to "@quest id=\"$questId\" title=\"Overclock Relay\"\n@step choice xp=100\nprompt: test?\nchoice: a\nchoice: b\nanswer: 0",
                    "stepCount" to 1,
                    "maxXp" to 100,
                    "enemyCount" to 4,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val listSnapshot = withTimeout(DEFAULT_TIMEOUT_MS) {
            firestore.collection("users").document(uid).collection("custom_quests").get().await()
        }
        assertThat(listSnapshot.documents.any { it.id == questId }).isTrue()
    }

    @Test
    fun eventLog_appendOnly_cannotBeDeleted() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val eventId = "evt_${UUID.randomUUID().toString().take(8)}"
        val docRef = firestore.collection("users").document(uid).collection("events_log").document(eventId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "type" to "quest_started",
                    "roomCode" to "SKOG",
                    "description" to "Audit test event",
                    "xpDelta" to 50,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val deleteEx = assertThrows(Exception::class.java) {
            runBlocking {
                withTimeout(DEFAULT_TIMEOUT_MS) {
                    docRef.delete().await()
                }
            }
        }
        val firestoreEx = checkNotNull(deleteEx.unwrapFirestoreException()) {
            "Expected FirebaseFirestoreException but got $deleteEx"
        }
        assertThat(firestoreEx.code).isEqualTo(FirebaseFirestoreException.Code.PERMISSION_DENIED)
    }

    private companion object {
        const val ALICE_EMAIL = "alice_test@skogai.net"
        const val BOB_EMAIL = "bob_test@skogai.net"
        const val DEFAULT_TIMEOUT_MS = 5000L
    }
}
