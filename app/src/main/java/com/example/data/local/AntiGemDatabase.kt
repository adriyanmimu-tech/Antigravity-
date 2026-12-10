package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "ai_providers")
data class AiProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val typeName: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val priority: Int,
    val enabled: Boolean,
    val cooldownUntilMs: Long,
    val requestsUsed: Int,
    val estimatedTokens: Long,
    val lastStatus: String
)

@Entity(tableName = "agent_messages")
data class AgentMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workspaceId: String,
    val roleName: String,
    val content: String,
    val providerLabel: String,
    val modelUsed: String,
    val failoverNote: String,
    val tokensEstimated: Int,
    val timestampMs: Long
)

@Entity(tableName = "git_snapshots")
data class GitSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workspaceId: String,
    val hash: String,
    val message: String,
    val branch: String,
    val filesChanged: Int,
    val timestampMs: Long
)

@Entity(tableName = "git_snapshot_files")
data class GitSnapshotFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val snapshotId: Long,
    val relativePath: String,
    val content: String
)

@Dao
interface AntiGemDao {
    @Query("SELECT * FROM ai_providers ORDER BY priority ASC, name ASC")
    fun observeProviders(): Flow<List<AiProviderEntity>>

    @Query("SELECT * FROM ai_providers ORDER BY priority ASC, name ASC")
    suspend fun getProvidersOnce(): List<AiProviderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(provider: AiProviderEntity)

    @Query("DELETE FROM ai_providers WHERE id = :id")
    suspend fun deleteProvider(id: String)

    @Query("SELECT * FROM agent_messages WHERE workspaceId = :workspaceId ORDER BY timestampMs ASC, id ASC")
    fun observeMessages(workspaceId: String): Flow<List<AgentMessageEntity>>

    @Query("SELECT * FROM agent_messages WHERE workspaceId = :workspaceId ORDER BY timestampMs ASC, id ASC")
    suspend fun getMessagesOnce(workspaceId: String): List<AgentMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: AgentMessageEntity): Long

    @Query("DELETE FROM agent_messages WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceMessages(workspaceId: String)

    @Query("SELECT * FROM git_snapshots WHERE workspaceId = :workspaceId ORDER BY timestampMs DESC, id DESC")
    fun observeSnapshots(workspaceId: String): Flow<List<GitSnapshotEntity>>

    @Query("SELECT * FROM git_snapshots WHERE workspaceId = :workspaceId ORDER BY timestampMs DESC, id DESC LIMIT 1")
    suspend fun getLatestSnapshot(workspaceId: String): GitSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: GitSnapshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshotFiles(files: List<GitSnapshotFileEntity>)

    @Query("SELECT * FROM git_snapshot_files WHERE snapshotId = :snapshotId")
    suspend fun getSnapshotFiles(snapshotId: Long): List<GitSnapshotFileEntity>

    @Query("DELETE FROM git_snapshots WHERE workspaceId = :workspaceId")
    suspend fun deleteWorkspaceSnapshots(workspaceId: String)
}

@Database(
    entities = [
        AiProviderEntity::class,
        AgentMessageEntity::class,
        GitSnapshotEntity::class,
        GitSnapshotFileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AntiGemDatabase : RoomDatabase() {
    abstract fun dao(): AntiGemDao

    companion object {
        @Volatile
        private var INSTANCE: AntiGemDatabase? = null

        fun getInstance(context: Context): AntiGemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AntiGemDatabase::class.java,
                    "antigem_ide.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
