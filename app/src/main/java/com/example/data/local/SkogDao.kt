package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SkogDao {

    @Query("SELECT * FROM quests ORDER BY updatedAt DESC")
    fun getAllQuests(): Flow<List<QuestEntity>>

    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1")
    suspend fun getQuestById(id: String): QuestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuest(quest: QuestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllQuests(quests: List<QuestEntity>)

    @Query("DELETE FROM quests WHERE id = :id")
    suspend fun deleteQuest(id: String)

    @Query("DELETE FROM quests")
    suspend fun clearQuests()

    // Mod Mutators
    @Query("SELECT * FROM mod_mutators ORDER BY id ASC")
    fun getAllMutators(): Flow<List<ModMutatorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMutators(mutators: List<ModMutatorEntity>)

    @Query("UPDATE mod_mutators SET isEnabled = :enabled WHERE id = :id")
    suspend fun updateMutatorEnabled(id: String, enabled: Boolean)

    // Events Log
    @Query("SELECT * FROM events_log ORDER BY id DESC LIMIT 150")
    fun getEventLogs(): Flow<List<EventLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventLog(log: EventLogEntity)

    @Query("DELETE FROM events_log")
    suspend fun clearLogs()
}
