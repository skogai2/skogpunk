package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.EventLogEntity
import com.example.data.local.ModMutatorEntity
import com.example.data.local.QuestEntity
import com.example.data.local.SkogDatabase
import com.example.model.Profile
import com.example.model.Quest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "GameRepository"

class GameRepository(
    private val context: Context,
    private val firestore: FirebaseFirestore
) {

    constructor(context: Context) : this(
        context = context,
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dao = SkogDatabase.getInstance(context).dao()
    private val auth = Firebase.auth

    private val prefs = context.getSharedPreferences("skog_player_prefs", Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadLocalProfile())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    val questsFlow: Flow<List<Quest>> = dao.getAllQuests().map { entities ->
        if (entities.isEmpty()) {
            QuestsRepository.allQuests
        } else {
            entities.map { it.toDomainQuest() }
        }
    }

    val questEntitiesFlow: Flow<List<QuestEntity>> = dao.getAllQuests()
    val mutatorsFlow: Flow<List<ModMutatorEntity>> = dao.getAllMutators()
    val eventLogsFlow: Flow<List<EventLogEntity>> = dao.getEventLogs()

    init {
        scope.launch {
            seedDatabaseIfEmpty()
            listenToAuthAndSync()
        }
    }

    private fun loadLocalProfile(): Profile {
        val handle = prefs.getString("handle", "NETRUNNER") ?: "NETRUNNER"
        val xp = prefs.getInt("lifetime_xp", 100)
        val contracts = prefs.getInt("contracts_completed", 0)
        val solvedSet = prefs.getStringSet("solved_quests", emptySet()) ?: emptySet()
        return Profile(
            handle = handle,
            lifetimeXp = xp,
            solvedQuestIds = solvedSet,
            contractsCompleted = contracts
        )
    }

    private fun saveLocalProfile(p: Profile) {
        prefs.edit()
            .putString("handle", p.handle)
            .putInt("lifetime_xp", p.lifetimeXp)
            .putInt("contracts_completed", p.contractsCompleted)
            .putStringSet("solved_quests", p.solvedQuestIds)
            .apply()
    }

    private suspend fun seedDatabaseIfEmpty() {
        val existing = dao.getQuestById("first-boot")
        if (existing == null) {
            val entities = QuestsRepository.allQuests.map { QuestEntity.fromDomain(it) }
            dao.insertAllQuests(entities)
        }
        val defaultMuts = QuestsRepository.defaultMutators
        dao.insertAllMutators(defaultMuts)
    }

    private fun listenToAuthAndSync() {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                scope.launch {
                    syncProfileWithFirestore(user.uid)
                    syncCustomQuestsWithFirestore(user.uid)
                }
            }
        }
    }

    private suspend fun syncProfileWithFirestore(uid: String) {
        val docRef = firestore.collection("users").document(uid)
        try {
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val cloudProfile = snapshot.toObject(UserProfileDocument::class.java)
                if (cloudProfile != null) {
                    _profile.update {
                        it.copy(
                            handle = cloudProfile.handle.ifBlank { it.handle },
                            lifetimeXp = maxOf(it.lifetimeXp, cloudProfile.lifetimeXp.toInt()),
                            contractsCompleted = maxOf(it.contractsCompleted, cloudProfile.contractsCompleted.toInt()),
                            solvedQuestIds = it.solvedQuestIds + cloudProfile.solvedQuestIds.toSet()
                        )
                    }
                    saveLocalProfile(_profile.value)
                }
            } else {
                // Initialize cloud profile
                val local = _profile.value
                val initialData = mapOf(
                    "userId" to uid,
                    "handle" to local.handle,
                    "lifetimeXp" to local.lifetimeXp,
                    "contractsCompleted" to local.contractsCompleted,
                    "solvedQuestIds" to local.solvedQuestIds.toList(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(initialData).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
        }
    }

    private suspend fun syncCustomQuestsWithFirestore(uid: String) {
        val colRef = firestore.collection("users").document(uid).collection("custom_quests")
        try {
            val snapshot = colRef.get().await()
            val cloudQuests = snapshot.toObjects(CustomQuestDocument::class.java)
            cloudQuests.forEach { cq ->
                val quest = QuestEntity(
                    id = cq.questId,
                    title = cq.title,
                    cabinetId = cq.cabinetId,
                    description = cq.description,
                    author = cq.author,
                    isCustomMod = true,
                    enemyCount = cq.enemyCount.toInt(),
                    enemySpeed = 1.0f,
                    fireRate = 1.0f,
                    shieldHp = 100,
                    gravityWell = false,
                    ricochetShots = false,
                    scriptSource = cq.rawScript,
                    stepCount = cq.stepCount.toInt(),
                    maxXp = cq.maxXp.toInt()
                )
                dao.upsertQuest(quest)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, colRef.path)
        }
    }

    fun updateHandle(newHandle: String) {
        val clean = newHandle.trim().take(16).ifBlank { "NETRUNNER" }
        _profile.update { it.copy(handle = clean) }
        saveLocalProfile(_profile.value)

        val uid = auth.currentUser?.uid ?: return
        scope.launch {
            val docRef = firestore.collection("users").document(uid)
            try {
                docRef.update(
                    mapOf(
                        "handle" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            }
        }
    }

    fun appendLog(type: String, roomCode: String, description: String, xpDelta: Int = 0) {
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        scope.launch {
            val entity = EventLogEntity(
                timestamp = timestamp,
                type = type,
                roomCode = roomCode,
                description = description,
                xpDelta = xpDelta
            )
            dao.insertEventLog(entity)

            val uid = auth.currentUser?.uid ?: return@launch
            val eventId = "evt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val logDoc = firestore.collection("users").document(uid).collection("events_log").document(eventId)
            try {
                logDoc.set(
                    mapOf(
                        "userId" to uid,
                        "type" to type,
                        "roomCode" to roomCode,
                        "description" to description,
                        "xpDelta" to xpDelta,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, logDoc.path)
            }
        }
    }

    fun recordCompletedQuest(questId: String, roomCode: String, earnedXp: Int) {
        _profile.update { current ->
            val updatedXp = current.lifetimeXp + earnedXp
            val updatedSolved = current.solvedQuestIds + questId
            val updatedContracts = current.contractsCompleted + 1
            current.copy(
                lifetimeXp = updatedXp,
                solvedQuestIds = updatedSolved,
                contractsCompleted = updatedContracts
            )
        }
        saveLocalProfile(_profile.value)

        appendLog(
            type = "quest_cleared",
            roomCode = roomCode,
            description = "Contract cleared: $questId (+$earnedXp XP)",
            xpDelta = earnedXp
        )

        val uid = auth.currentUser?.uid ?: return
        scope.launch {
            val docRef = firestore.collection("users").document(uid)
            try {
                docRef.update(
                    mapOf(
                        "lifetimeXp" to _profile.value.lifetimeXp,
                        "contractsCompleted" to _profile.value.contractsCompleted,
                        "solvedQuestIds" to _profile.value.solvedQuestIds.toList(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            }
        }
    }

    suspend fun saveCustomQuest(quest: Quest, roomCode: String) {
        val entity = QuestEntity.fromDomain(quest.copy(isCustomMod = true))
        dao.upsertQuest(entity)

        appendLog(
            type = "mod_saved",
            roomCode = roomCode,
            description = "Custom quest '${quest.title}' stored to local SQL and cloud repository."
        )

        val uid = auth.currentUser?.uid ?: return
        val docRef = firestore.collection("users").document(uid).collection("custom_quests").document(quest.id)
        try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "questId" to quest.id,
                    "title" to quest.title,
                    "cabinetId" to quest.cabinet.id,
                    "description" to quest.description,
                    "author" to quest.author,
                    "rawScript" to quest.rawScript,
                    "stepCount" to quest.stepCount,
                    "maxXp" to quest.maxXp,
                    "enemyCount" to quest.arenaModifiers.enemyCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
        }
    }

    suspend fun deleteQuest(questId: String, roomCode: String) {
        dao.deleteQuest(questId)
        appendLog(
            type = "mod_deleted",
            roomCode = roomCode,
            description = "Quest '$questId' purged from database."
        )

        val uid = auth.currentUser?.uid ?: return
        val docRef = firestore.collection("users").document(uid).collection("custom_quests").document(questId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
        }
    }

    suspend fun toggleMutator(id: String, enabled: Boolean, roomCode: String) {
        dao.updateMutatorEnabled(id, enabled)
        appendLog(
            type = "mutator_toggled",
            roomCode = roomCode,
            description = "Mutator '$id' state flipped to ${if (enabled) "ONLINE" else "OFFLINE"}."
        )
    }

    suspend fun resetFactoryDatabase(roomCode: String) {
        dao.clearQuests()
        val entities = QuestsRepository.allQuests.map { QuestEntity.fromDomain(it) }
        dao.insertAllQuests(entities)
        dao.insertAllMutators(QuestsRepository.defaultMutators)
        appendLog(
            type = "database_reset",
            roomCode = roomCode,
            description = "SQLite tables reset to factory firmware state."
        )
    }
}
