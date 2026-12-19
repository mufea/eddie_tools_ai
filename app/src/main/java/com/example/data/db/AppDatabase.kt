package com.example.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelValue: String = "openai",
    val userEmail: String? = null,
    val isPinned: Boolean = false
)

data class ChatMessageSearchHit(
    val sessionId: String,
    val text: String,
    val timestamp: Long
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String, // "USER" or "MODEL"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false
)

@Entity(tableName = "generated_images")
data class GeneratedImageEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val imageUrl: String,
    val style: String,
    val aspectRatio: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null,
    val model: String = "imagen3"
)

@Entity(tableName = "generated_videos")
data class GeneratedVideoEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val videoUrl: String,
    val style: String,
    val aspectRatio: String,
    val resolution: String,
    val duration: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null,
    val model: String = "Unknown"
)

@Entity(tableName = "generated_music")
data class GeneratedMusicEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val musicUrl: String,
    val genre: String,
    val duration: String,
    val tempo: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null,
    val model: String = "Unknown"
)

@Entity(tableName = "generated_voiceovers")
data class GeneratedVoiceoverEntity(
    @PrimaryKey val id: String,
    val title: String,
    val scriptPreview: String,
    val segmentsJson: String,
    val audioUrl: String,
    val voiceName: String,
    val voiceId: String,
    val language: String,
    val pace: String,
    val model: String,
    val segmentCount: Int = 1,
    val totalCharacters: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null
)

@Entity(tableName = "transcriptions")
data class TranscriptionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val text: String,
    val segmentsJson: String = "",
    val srtContent: String = "",
    val languageCode: String = "",
    val sourceType: String = "live_mic", // "live_mic", "recorded", "uploaded"
    val engineLabel: String = "On-Device SpeechRecognizer",
    val durationSeconds: Double = 0.0,
    val wordCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null
)

@Entity(tableName = "user_memories")
data class UserMemoryEntity(
    @PrimaryKey val id: String,
    val key: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null
)

@Entity(tableName = "token_usages")
data class TokenUsageEntity(
    @PrimaryKey val id: String,
    val featureType: String, // "Text Generation", "Image Generation", "Video Generation", "Music Generation", etc.
    val detail: String,
    val tokenCost: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null
)


// --- DAO (Data Access Object) ---

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY isPinned DESC, timestamp DESC")
    fun getAllSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE userEmail = :email ORDER BY isPinned DESC, timestamp DESC")
    fun getSessionsForUser(email: String): Flow<List<ChatSessionEntity>>

    // Use Upsert so session updates do not trigger DELETE + CASCADE on chat_messages
    @Upsert
    suspend fun insertSession(session: ChatSessionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSessionIfAbsent(session: ChatSessionEntity)

    @Query("UPDATE chat_sessions SET isPinned = :isPinned WHERE id = :sessionId")
    suspend fun updateSessionPinned(sessionId: String, isPinned: Boolean)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT COUNT(*) FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun getMessageCountForSession(sessionId: String): Int

    @Query(
        """
        SELECT m.sessionId AS sessionId, m.text AS text, m.timestamp AS timestamp
        FROM chat_messages m
        INNER JOIN chat_sessions s ON s.id = m.sessionId
        WHERE LOWER(m.text) LIKE '%' || LOWER(:query) || '%'
        ORDER BY m.timestamp DESC
        LIMIT 60
        """
    )
    suspend fun searchMessagesByContent(query: String): List<ChatMessageSearchHit>

    @Query(
        """
        SELECT m.sessionId AS sessionId, m.text AS text, m.timestamp AS timestamp
        FROM chat_messages m
        INNER JOIN chat_sessions s ON s.id = m.sessionId
        WHERE s.userEmail = :email AND LOWER(m.text) LIKE '%' || LOWER(:query) || '%'
        ORDER BY m.timestamp DESC
        LIMIT 60
        """
    )
    suspend fun searchMessagesByContentForUser(email: String, query: String): List<ChatMessageSearchHit>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessageInternal(message: ChatMessageEntity)

    // Ensure parent ChatSessionEntity exists before inserting ChatMessageEntity
    @Transaction
    suspend fun insertMessage(message: ChatMessageEntity) {
        insertSessionIfAbsent(
            ChatSessionEntity(
                id = message.sessionId,
                title = message.text.take(40).ifBlank { "New Chat" },
                timestamp = message.timestamp
            )
        )
        insertMessageInternal(message)
    }

    @Query("UPDATE chat_messages SET isBookmarked = :isBookmarked WHERE id = :messageId")
    suspend fun updateMessageBookmark(messageId: String, isBookmarked: Boolean)

    @Query("UPDATE chat_messages SET text = :newText WHERE id = :messageId")
    suspend fun updateMessageText(messageId: String, newText: String)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("DELETE FROM chat_messages WHERE id IN (:messageIds)")
    suspend fun deleteMessagesByIds(messageIds: List<String>)

    @Query("SELECT * FROM chat_messages WHERE isBookmarked = 1 ORDER BY timestamp DESC")
    fun getBookmarkedMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedImage(image: GeneratedImageEntity)

    @Query("SELECT * FROM generated_images ORDER BY timestamp DESC")
    fun getAllGeneratedImages(): Flow<List<GeneratedImageEntity>>

    @Query("SELECT * FROM generated_images WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getGeneratedImagesForUser(email: String): Flow<List<GeneratedImageEntity>>

    @Query("SELECT * FROM generated_images WHERE id = :imageId LIMIT 1")
    suspend fun getGeneratedImageById(imageId: String): GeneratedImageEntity?

    @Query("DELETE FROM generated_images WHERE id = :imageId")
    suspend fun deleteGeneratedImageById(imageId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedVideo(video: GeneratedVideoEntity)

    @Query("SELECT * FROM generated_videos ORDER BY timestamp DESC")
    fun getAllGeneratedVideos(): Flow<List<GeneratedVideoEntity>>

    @Query("SELECT * FROM generated_videos WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getGeneratedVideosForUser(email: String): Flow<List<GeneratedVideoEntity>>

    @Query("DELETE FROM generated_videos WHERE id = :videoId")
    suspend fun deleteGeneratedVideoById(videoId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedMusic(music: GeneratedMusicEntity)

    @Query("SELECT * FROM generated_music ORDER BY timestamp DESC")
    fun getAllGeneratedMusic(): Flow<List<GeneratedMusicEntity>>

    @Query("SELECT * FROM generated_music WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getGeneratedMusicForUser(email: String): Flow<List<GeneratedMusicEntity>>

    @Query("SELECT * FROM generated_music WHERE id = :musicId LIMIT 1")
    suspend fun getGeneratedMusicById(musicId: String): GeneratedMusicEntity?

    @Query("DELETE FROM generated_music WHERE id = :musicId")
    suspend fun deleteGeneratedMusicById(musicId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedVoiceover(voiceover: GeneratedVoiceoverEntity)

    @Query("SELECT * FROM generated_voiceovers ORDER BY timestamp DESC")
    fun getAllGeneratedVoiceovers(): Flow<List<GeneratedVoiceoverEntity>>

    @Query("SELECT * FROM generated_voiceovers WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getGeneratedVoiceoversForUser(email: String): Flow<List<GeneratedVoiceoverEntity>>

    @Query("DELETE FROM generated_voiceovers WHERE id = :voiceoverId")
    suspend fun deleteGeneratedVoiceoverById(voiceoverId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscription(transcription: TranscriptionEntity)

    @Query("SELECT * FROM transcriptions ORDER BY timestamp DESC")
    fun getAllTranscriptions(): Flow<List<TranscriptionEntity>>

    @Query("SELECT * FROM transcriptions WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getTranscriptionsForUser(email: String): Flow<List<TranscriptionEntity>>

    @Query("DELETE FROM transcriptions WHERE id = :transcriptionId")
    suspend fun deleteTranscriptionById(transcriptionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: UserMemoryEntity)

    @Query("SELECT * FROM user_memories ORDER BY timestamp DESC")
    fun getAllMemories(): Flow<List<UserMemoryEntity>>

    @Query("SELECT * FROM user_memories WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getMemoriesForUser(email: String): Flow<List<UserMemoryEntity>>

    @Query("DELETE FROM user_memories WHERE id = :id")
    suspend fun deleteMemoryById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTokenUsage(usage: TokenUsageEntity)

    @Query("SELECT * FROM token_usages ORDER BY timestamp DESC")
    fun getAllTokenUsages(): Flow<List<TokenUsageEntity>>

    @Query("SELECT * FROM token_usages WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getTokenUsagesForUser(email: String): Flow<List<TokenUsageEntity>>

    @Query("DELETE FROM token_usages")
    suspend fun deleteAllTokenUsages()

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM chat_sessions")
    suspend fun deleteAllSessions()
}

// --- AppDatabase class ---

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        GeneratedImageEntity::class,
        GeneratedVideoEntity::class,
        GeneratedMusicEntity::class,
        GeneratedVoiceoverEntity::class,
        TranscriptionEntity::class,
        UserMemoryEntity::class,
        TokenUsageEntity::class
    ],
    version = 13,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE generated_music ADD COLUMN model TEXT NOT NULL DEFAULT 'Unknown'")
            }
        }

        private val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_sessions ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS generated_voiceovers (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        scriptPreview TEXT NOT NULL,
                        segmentsJson TEXT NOT NULL,
                        audioUrl TEXT NOT NULL,
                        voiceName TEXT NOT NULL,
                        voiceId TEXT NOT NULL,
                        language TEXT NOT NULL,
                        pace TEXT NOT NULL,
                        model TEXT NOT NULL,
                        segmentCount INTEGER NOT NULL DEFAULT 1,
                        totalCharacters INTEGER NOT NULL DEFAULT 0,
                        timestamp INTEGER NOT NULL,
                        userEmail TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_12_13 = object : androidx.room.migration.Migration(12, 13) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transcriptions (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        text TEXT NOT NULL,
                        segmentsJson TEXT NOT NULL DEFAULT '',
                        srtContent TEXT NOT NULL DEFAULT '',
                        languageCode TEXT NOT NULL DEFAULT '',
                        sourceType TEXT NOT NULL DEFAULT 'live_mic',
                        engineLabel TEXT NOT NULL DEFAULT 'On-Device SpeechRecognizer',
                        durationSeconds REAL NOT NULL DEFAULT 0.0,
                        wordCount INTEGER NOT NULL DEFAULT 0,
                        timestamp INTEGER NOT NULL,
                        userEmail TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            try {
                val field = android.database.CursorWindow::class.java.getDeclaredField("sCursorWindowSize")
                field.isAccessible = true
                field.set(null, 50 * 1024 * 1024) // Override CursorWindow size to 50MB to support larger Base64 blob fields safely
            } catch (e: Exception) {
                android.util.Log.e("AppDatabase", "Failed to override CursorWindow size", e)
            }
            return INSTANCE ?: synchronized(this) {
                val db = INSTANCE ?: try {
                    Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        "ai_chat_database"
                    )
                    .addMigrations(MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build()
                } catch (e: Throwable) {
                    android.util.Log.e("AppDatabase", "Error initializing database, recreating...", e)
                    try {
                        context.applicationContext.deleteDatabase("ai_chat_database")
                        Room.databaseBuilder(
                            context.applicationContext,
                            AppDatabase::class.java,
                            "ai_chat_database"
                        )
                        .addMigrations(MIGRATION_9_10, MIGRATION_10_11)
                        .allowMainThreadQueries()
                        .fallbackToDestructiveMigration()
                        .build()
                    } catch (ex: Throwable) {
                        android.util.Log.e("AppDatabase", "Fallback to in-memory database due to persistent error", ex)
                        try {
                            Room.inMemoryDatabaseBuilder(
                                context.applicationContext,
                                AppDatabase::class.java
                            )
                            .allowMainThreadQueries()
                            .fallbackToDestructiveMigration()
                            .build()
                        } catch (fatal: Throwable) {
                            android.util.Log.e("AppDatabase", "Fatal error building database", fatal)
                            throw fatal
                        }
                    }
                }
                INSTANCE = db
                db
            }
        }
    }
}
