package com.itachi.assistant.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MemoryEntity::class,
        TaskEntity::class,
        AuditEventEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ItachiDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun taskDao(): TaskDao
    abstract fun auditDao(): AuditDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: ItachiDatabase? = null

        fun getInstance(context: Context): ItachiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ItachiDatabase::class.java,
                    "itachi.db"
                )
                    // Never use fallbackToDestructiveMigration(): user memories/tasks/chat/audit must survive upgrades.
                    // Add explicit Migration objects here when schema version increases.
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
