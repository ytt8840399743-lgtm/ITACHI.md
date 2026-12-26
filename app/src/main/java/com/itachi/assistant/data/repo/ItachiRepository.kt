package com.itachi.assistant.data.repo

import com.itachi.assistant.core.model.AuditResult
import com.itachi.assistant.core.model.MemoryCategory
import com.itachi.assistant.core.model.TaskPriority
import com.itachi.assistant.core.model.TaskState
import com.itachi.assistant.data.db.AuditEventEntity
import com.itachi.assistant.data.db.ChatMessageEntity
import com.itachi.assistant.data.db.ItachiDatabase
import com.itachi.assistant.data.db.MemoryEntity
import com.itachi.assistant.data.db.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

class ItachiRepository(private val db: ItachiDatabase) {

    val memories: Flow<List<MemoryEntity>> = db.memoryDao().observeAll()
    val tasks: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val auditEvents: Flow<List<AuditEventEntity>> = db.auditDao().observeRecent()
    val messages: Flow<List<ChatMessageEntity>> = db.chatDao().observeAll()

    suspend fun saveMemory(
        text: String,
        category: MemoryCategory = MemoryCategory.NOTE,
        correlationId: String = newId("corr")
    ): MemoryEntity {
        val now = nowIso()
        val entity = MemoryEntity(
            id = newId("mem"),
            text = text.trim(),
            category = category.name,
            source = "owner",
            createdAtIso = now,
            updatedAtIso = now,
            correlationId = correlationId
        )
        db.memoryDao().upsert(entity)
        logAudit(
            correlationId = correlationId,
            action = "memory.save",
            target = entity.id,
            result = AuditResult.SUCCESS,
            evidence = "Saved ${category.name} memory (${entity.text.length} chars)"
        )
        return entity
    }

    suspend fun deleteMemory(id: String, correlationId: String = newId("corr")) {
        db.memoryDao().deleteById(id)
        logAudit(
            correlationId = correlationId,
            action = "memory.delete",
            target = id,
            result = AuditResult.SUCCESS,
            evidence = "Deleted memory $id"
        )
    }

    suspend fun getRecentMemories(limit: Int = 20): List<MemoryEntity> =
        db.memoryDao().getRecent(limit)

    suspend fun createTask(
        title: String,
        priority: TaskPriority = TaskPriority.NORMAL,
        correlationId: String = newId("corr")
    ): TaskEntity {
        val now = nowIso()
        val entity = TaskEntity(
            id = newId("tsk"),
            title = title.trim(),
            state = TaskState.QUEUED.name,
            priority = priority.name,
            source = "owner",
            createdAtIso = now,
            updatedAtIso = now,
            correlationId = correlationId,
            idempotencyKey = newId("idem")
        )
        db.taskDao().upsert(entity)
        logAudit(
            correlationId = correlationId,
            action = "task.create",
            target = entity.id,
            result = AuditResult.SUCCESS,
            evidence = "Created task: ${entity.title}"
        )
        return entity
    }

    suspend fun getActiveTasks(): List<TaskEntity> = db.taskDao().getActive()

    suspend fun updateTaskState(
        id: String,
        newState: TaskState,
        correlationId: String = newId("corr")
    ) {
        db.taskDao().updateState(id, newState.name, nowIso())
        logAudit(
            correlationId = correlationId,
            action = "task.state",
            target = id,
            result = AuditResult.SUCCESS,
            evidence = "Task moved to ${newState.name}"
        )
    }

    suspend fun deleteTask(id: String, correlationId: String = newId("corr")) {
        db.taskDao().deleteById(id)
        logAudit(
            correlationId = correlationId,
            action = "task.delete",
            target = id,
            result = AuditResult.SUCCESS,
            evidence = "Deleted task $id"
        )
    }

    suspend fun addMessage(
        role: String,
        content: String,
        provider: String
    ): ChatMessageEntity {
        val entity = ChatMessageEntity(
            id = newId("msg"),
            role = role,
            content = content,
            provider = provider,
            createdAtIso = nowIso()
        )
        db.chatDao().insert(entity)
        return entity
    }

    suspend fun getRecentMessages(limit: Int = 10): List<ChatMessageEntity> =
        db.chatDao().getRecent(limit).reversed()

    suspend fun clearChat() {
        db.chatDao().clearAll()
    }

    suspend fun logAudit(
        correlationId: String,
        action: String,
        target: String,
        result: AuditResult,
        evidence: String
    ) {
        db.auditDao().insert(
            AuditEventEntity(
                id = newId("aud"),
                correlationId = correlationId,
                action = action,
                target = target,
                result = result.name,
                evidence = evidence,
                createdAtIso = nowIso()
            )
        )
    }

    companion object {
        fun newId(prefix: String): String =
            "${prefix}_${UUID.randomUUID().toString().take(12)}"

        fun nowIso(): String = Instant.now().toString()
    }
}
