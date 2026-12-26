package com.itachi.assistant.core.commands

import com.itachi.assistant.core.model.MemoryCategory

sealed interface LocalCommand {
    data class Remember(val text: String, val category: MemoryCategory = MemoryCategory.NOTE) : LocalCommand
    data object ListMemories : LocalCommand
    data class AddTask(val title: String) : LocalCommand
    data object ListTasks : LocalCommand
    data object EmergencyStop : LocalCommand
    data object Resume : LocalCommand
    data object Status : LocalCommand
    data object Help : LocalCommand
    data object None : LocalCommand
}

object LocalCommandParser {
    private val rememberPrefixes = listOf(
        "remember that ",
        "remember: ",
        "remember ",
        "save memory ",
        "yaad rakhna ",
        "yaad rakho ",
        "note: ",
        "note "
    )

    private val taskPrefixes = listOf(
        "add task ",
        "create task ",
        "remind me to ",
        "todo: ",
        "todo ",
        "task: ",
        "task "
    )

    fun parse(rawInput: String): LocalCommand {
        val trimmed = rawInput.trim()
        val lower = trimmed.lowercase()

        if (trimmed.isEmpty()) return LocalCommand.None

        // Emergency stop / resume
        if (lower in setOf("stop", "emergency stop", "halt", "itachi stop", "ruk jao", "ruko")) {
            return LocalCommand.EmergencyStop
        }
        if (lower in setOf("resume", "itachi resume", "start again", "chalu karo")) {
            return LocalCommand.Resume
        }

        // Status / Help
        if (lower in setOf("status", "system status", "itachi status")) {
            return LocalCommand.Status
        }
        if (lower in setOf("help", "/help", "commands", "what can you do")) {
            return LocalCommand.Help
        }

        // List memories
        if (lower in setOf(
                "what do you remember",
                "list memories",
                "show memories",
                "my memories",
                "memories",
                "kya yaad hai"
            )
        ) {
            return LocalCommand.ListMemories
        }

        // List tasks
        if (lower in setOf(
                "list tasks",
                "show tasks",
                "my tasks",
                "tasks",
                "reminders",
                "show reminders"
            )
        ) {
            return LocalCommand.ListTasks
        }

        // Remember note
        for (prefix in rememberPrefixes) {
            if (lower.startsWith(prefix)) {
                val body = trimmed.substring(prefix.length).trim()
                if (body.isNotEmpty()) {
                    val category = when {
                        body.lowercase().contains("prefer") || body.lowercase().contains("like ") ->
                            MemoryCategory.PREFERENCE
                        body.lowercase().contains("decid") ->
                            MemoryCategory.DECISION
                        body.lowercase().contains("will ") || body.lowercase().contains("promise") ->
                            MemoryCategory.COMMITMENT
                        else -> MemoryCategory.NOTE
                    }
                    return LocalCommand.Remember(body, category)
                }
            }
        }

        // Add task
        for (prefix in taskPrefixes) {
            if (lower.startsWith(prefix)) {
                val body = trimmed.substring(prefix.length).trim()
                if (body.isNotEmpty()) {
                    return LocalCommand.AddTask(body)
                }
            }
        }

        return LocalCommand.None
    }
}
