package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ArenaModifiers
import com.example.model.Cabinet
import com.example.model.LogEntry
import com.example.model.Quest
import com.example.engine.SkogScriptParser
import com.example.engine.ScriptParseResult

@Entity(tableName = "quests")
data class QuestEntity(
    @PrimaryKey val id: String,
    val title: String,
    val cabinetId: String,
    val description: String,
    val author: String,
    val isCustomMod: Boolean,
    val enemyCount: Int,
    val enemySpeed: Float,
    val fireRate: Float,
    val shieldHp: Int,
    val gravityWell: Boolean,
    val ricochetShots: Boolean,
    val scriptSource: String,
    val stepCount: Int,
    val maxXp: Int,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomainQuest(): Quest {
        val parsed = SkogScriptParser.parse(scriptSource, author)
        return if (parsed is ScriptParseResult.Success) {
            parsed.quest.copy(
                id = id,
                title = title,
                cabinet = Cabinet.fromId(cabinetId),
                description = description,
                author = author,
                isCustomMod = isCustomMod,
                arenaModifiers = ArenaModifiers(
                    enemyCount = enemyCount,
                    enemySpeedMultiplier = enemySpeed,
                    playerFireRateMultiplier = fireRate,
                    shieldHp = shieldHp,
                    gravityWell = gravityWell,
                    ricochetShots = ricochetShots
                ),
                rawScript = scriptSource
            )
        } else {
            Quest(
                id = id,
                title = title,
                cabinet = Cabinet.fromId(cabinetId),
                description = description,
                steps = emptyList(),
                author = author,
                isCustomMod = isCustomMod,
                arenaModifiers = ArenaModifiers(
                    enemyCount = enemyCount,
                    enemySpeedMultiplier = enemySpeed,
                    playerFireRateMultiplier = fireRate,
                    shieldHp = shieldHp,
                    gravityWell = gravityWell,
                    ricochetShots = ricochetShots
                ),
                rawScript = scriptSource
            )
        }
    }

    companion object {
        fun fromDomain(quest: Quest): QuestEntity {
            return QuestEntity(
                id = quest.id,
                title = quest.title,
                cabinetId = quest.cabinet.id,
                description = quest.description,
                author = quest.author,
                isCustomMod = quest.isCustomMod,
                enemyCount = quest.arenaModifiers.enemyCount,
                enemySpeed = quest.arenaModifiers.enemySpeedMultiplier,
                fireRate = quest.arenaModifiers.playerFireRateMultiplier,
                shieldHp = quest.arenaModifiers.shieldHp,
                gravityWell = quest.arenaModifiers.gravityWell,
                ricochetShots = quest.arenaModifiers.ricochetShots,
                scriptSource = SkogScriptParser.toScript(quest),
                stepCount = quest.stepCount,
                maxXp = quest.maxXp,
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}

@Entity(tableName = "mod_mutators")
data class ModMutatorEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val scriptHook: String,
    val isEnabled: Boolean,
    val fireRateBonus: Float = 0f,
    val shieldBonus: Int = 0,
    val ricochetEnabled: Boolean = false,
    val revealHintPrefix: Boolean = false,
    val xpMultiplier: Float = 1.0f
)

@Entity(tableName = "events_log")
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: String,
    val type: String,
    val roomCode: String,
    val description: String,
    val xpDelta: Int = 0
) {
    fun toDomainLog(): LogEntry = LogEntry(
        timestamp = timestamp,
        type = type,
        description = description,
        xpDelta = xpDelta
    )
}
