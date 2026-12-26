package com.itachi.assistant.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val text: String,
    val category: String,
    val source: String = "owner",
    val createdAtIso: String,
    val updatedAtIso: String,
    val correlationId: String,
    val revision: Int = 1
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val state: String,
    val priority: String,
    val source: String = "owner",
    val createdAtIso: String,
    val updatedAtIso: String,
    val correlationId: String,
    val idempotencyKey: String,
    val revision: Int = 1
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey val id: String,
    val correlationId: String,
    val action: String,
    val target: String,
    val result: String,
    val evidence: String,
    val createdAtIso: String
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val content: String,
    val provider: String,
    val createdAtIso: String
)
