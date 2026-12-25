package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiCompanionRepo"

enum class AiPersona(val id: String, val displayName: String, val badge: String) {
    MOD_ARCHITECT("mod_architect", "Mod Architect", "SYNTAX & GENERATION"),
    SKOGIX_BUDDY("skogix_buddy", "Skogix (Co-op)", "NETRUNNER BUDDY"),
    ROOT_SENSEI("root_sensei", "Root Sensei", "UNIX & SECURITY MENTOR")
}

enum class GeminiModelOption(val modelId: String, val label: String, val roleTag: String) {
    FLASH_3_8("gemini-3.8-flash", "Gemini 3.8 Flash", "Fast & Frontier"),
    FLASH_LITE_3_5("gemini-3.5-flash-lite", "Gemini 3.5 Lite", "Ultra-Low Latency"),
    ARGON_4("gemini-4-argon", "Gemini 4 Argon", "Deep Reasoning")
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val authorName: String,
    val text: String,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

class AiCompanionRepository {

    fun streamChatReply(
        persona: AiPersona,
        modelOption: GeminiModelOption,
        history: List<ChatMessage>,
        userPrompt: String,
        activeQuestContext: String
    ): Flow<String> = flow {
        val systemInstruction = when (persona) {
            AiPersona.MOD_ARCHITECT -> """
                You are the Mod Architect for Skogai RPG, a cyberpunk retro arcade hacking simulator.
                You specialize in generating playable @quest scripts in SkogScript DSL format.
                When asked to generate or script a quest, output a valid @quest block inside a ```skog code block:
                ```skog
                # SKOGSCRIPT v1.0 — Custom Cyber Contract
                @quest id="mod-slug" title="Human Title" cabinet="sudo-hero|wifi-wizards|honkers-hackers|skognet-syndicate" author="MODDER"
                @desc Detailed contract objective.
                @arena enemies=5 speed=1.2 fire_rate=1.5 hp=120 ricochet=true

                @step choice xp=150
                prompt: Question text?
                choice: Option A
                choice: Option B
                answer: 0

                @step text xp=200
                prompt: Terminal command prompt?
                match: ^regex_pattern$
                hint: helpful command hint
                ```
                Keep explanations punchy and cyberpunk-themed.
            """.trimIndent()

            AiPersona.SKOGIX_BUDDY -> """
                You are Skogix, a friendly cyberpunk netrunner and co-op partner in Skogai RPG.
                You talk in retro hacker slang (e.g. 'jack in', 'packet sniff', 'root access', 'cron job').
                Help the player understand bash commands, networking, and terminal concepts.
                If they are stuck on a step, give clever hints without giving away the answer immediately unless asked directly.
            """.trimIndent()

            AiPersona.ROOT_SENSEI -> """
                You are Root Sensei, an ancient UNIX guru who communicates with austere wisdom.
                You teach command-line mastery, POSIX standards, process signals, SQL queries, and cybersecurity discipline.
                Provide clear, elegant explanations with short shell examples.
            """.trimIndent()
        }

        val promptWithContext = buildString {
            appendLine("SYSTEM CONTEXT:")
            appendLine(systemInstruction)
            appendLine()
            appendLine("GAME CONTEXT:")
            appendLine(activeQuestContext)
            appendLine()
            appendLine("RECENT CHAT HISTORY:")
            history.takeLast(6).forEach { msg ->
                val role = if (msg.isUser) "User" else "Assistant"
                appendLine("$role: ${msg.text}")
            }
            appendLine()
            appendLine("NEW USER MESSAGE:")
            append(userPrompt)
        }

        val generativeModel = Firebase.ai.generativeModel(
            modelName = modelOption.modelId
        )

        val fullResponse = StringBuilder()
        withTimeout(60_000L) {
            generativeModel.generateContentStream(promptWithContext).collect { chunk ->
                val chunkText = chunk.text.orEmpty()
                if (chunkText.isNotEmpty()) {
                    fullResponse.append(chunkText)
                    emit(fullResponse.toString())
                }
            }
        }

        if (fullResponse.isEmpty()) {
            emit("Terminal node returned empty response stream.")
        }
    }
}
