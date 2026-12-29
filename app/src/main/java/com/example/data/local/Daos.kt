package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AetherDao {

    // --- Conversations & Pagination ---
    @Query("""
        SELECT * FROM conversations
        WHERE userId = :userId AND isArchived = 0
        ORDER BY isPinned DESC, updatedAt DESC
        LIMIT :limit
    """)
    fun observeActiveConversations(userId: String, limit: Int = 50): Flow<List<ConversationEntity>>

    @Query("""
        SELECT * FROM conversations
        WHERE userId = :userId AND isArchived = 1
        ORDER BY updatedAt DESC
    """)
    fun observeArchivedConversations(userId: String): Flow<List<ConversationEntity>>

    @Query("""
        SELECT * FROM conversations
        WHERE userId = :userId AND isPinned = 1 AND isArchived = 0
        ORDER BY updatedAt DESC
    """)
    fun observePinnedConversations(userId: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    suspend fun getConversationById(conversationId: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    fun observeConversationById(conversationId: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedConversations(userId: String): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :newTitle, updatedAt = :updatedAt, syncStatus = 'PENDING_SYNC' WHERE id = :conversationId")
    suspend fun renameConversation(conversationId: String, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET title = :newTitle, updatedAt = :updatedAt, syncStatus = 'PENDING_SYNC' WHERE id = :conversationId")
    suspend fun updateConversationTitle(conversationId: String, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :conversationId")
    suspend fun setConversationPinned(conversationId: String, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :conversationId")
    suspend fun setConversationArchived(conversationId: String, isArchived: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET messageCount = :count, lastMessagePreview = :preview, updatedAt = :updatedAt WHERE id = :conversationId")
    suspend fun updateConversationMessageCount(conversationId: String, count: Int, preview: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET draftText = :draft WHERE id = :conversationId")
    suspend fun updateDraftText(conversationId: String, draft: String)

    @Query("UPDATE conversations SET syncStatus = :status WHERE id = :conversationId")
    suspend fun updateConversationSyncStatus(conversationId: String, status: String)

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("DELETE FROM conversations WHERE userId = :userId")
    suspend fun clearAllConversations(userId: String)

    // --- Messages & Pagination ---
    @Query("""
        SELECT * FROM messages
        WHERE conversationId = :conversationId
        ORDER BY createdAt ASC
        LIMIT :limit
    """)
    fun observeMessagesForConversation(conversationId: String, limit: Int = 100): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getMessagesForConversationOnce(conversationId: String): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE conversationId = :conversationId")
    suspend fun getMessageCountForConversation(conversationId: String): Int

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("UPDATE messages SET content = :content, isStreaming = :isStreaming, updatedAt = :updatedAt WHERE id = :messageId")
    suspend fun updateMessageContent(messageId: String, content: String, isStreaming: Boolean = false, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE messages SET isLoadingSearchCards = :isLoading, updatedAt = :updatedAt WHERE id = :messageId")
    suspend fun setMessageLoadingSearchCards(messageId: String, isLoading: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("""
        UPDATE messages 
        SET sourcesJson = :sourcesJson,
            productsJson = :productsJson,
            videosJson = :videosJson,
            searchStatusNotice = :searchStatusNotice,
            isLoadingSearchCards = 0,
            updatedAt = :updatedAt
        WHERE id = :messageId
    """)
    suspend fun updateMessageRichCards(
        messageId: String,
        sourcesJson: String?,
        productsJson: String?,
        videosJson: String?,
        searchStatusNotice: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE messages SET content = :content, generatedImageUrl = :imageUrl, generatedImagePrompt = :imagePrompt, generatedImageAspectRatio = :aspectRatio, isStreaming = 0, updatedAt = :updatedAt WHERE id = :messageId")
    suspend fun updateMessageGeneratedImage(
        messageId: String,
        content: String,
        imageUrl: String?,
        imagePrompt: String,
        aspectRatio: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE messages SET marketingTaskJson = :marketingTaskJson, isStreaming = :isStreaming, updatedAt = :updatedAt WHERE id = :messageId")
    suspend fun updateMessageMarketingTask(
        messageId: String,
        marketingTaskJson: String?,
        isStreaming: Boolean = false,
        updatedAt: Long = System.currentTimeMillis()
    )


    @Query("UPDATE messages SET content = :content, generatedVideoJson = :generatedVideoJson, isStreaming = 0, updatedAt = :updatedAt WHERE id = :messageId")
    suspend fun updateMessageGeneratedVideo(
        messageId: String,
        content: String,
        generatedVideoJson: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("""
        DELETE FROM messages 
        WHERE content LIKE '%Regarding your message%' 
           OR content LIKE '%Direct Answer & Context%' 
           OR content LIKE '%Automatic Internal Routing%'
           OR content LIKE '%Here is a complete response%'
    """)
    suspend fun purgeLegacyTemplateMessages()

    @Query("UPDATE messages SET content = :errorMessage, isError = 1, isStreaming = 0, updatedAt = :updatedAt WHERE id = :messageId")
    suspend fun updateMessageError(messageId: String, errorMessage: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    // --- Attachments ---
    @Query("SELECT * FROM attachments WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeAttachmentsForConversation(conversationId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getAttachmentsForConversationOnce(conversationId: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAllUserAttachments(userId: String): Flow<List<AttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE id = :attachmentId")
    suspend fun deleteAttachment(attachmentId: String)

    // --- Global Search ---
    @Query("""
        SELECT DISTINCT c.* FROM conversations c
        LEFT JOIN messages m ON c.id = m.conversationId
        WHERE c.userId = :userId
        AND (
            c.title LIKE '%' || :query || '%'
            OR m.content LIKE '%' || :query || '%'
        )
        ORDER BY c.updatedAt DESC
        LIMIT 50
    """)
    suspend fun searchConversations(userId: String, query: String): List<ConversationEntity>

    @Query("""
        SELECT * FROM messages
        WHERE userId = :userId AND content LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
        LIMIT 50
    """)
    suspend fun searchMessages(userId: String, query: String): List<MessageEntity>

    // --- Recent Searches ---
    @Query("SELECT * FROM recent_searches WHERE userId = :userId ORDER BY searchedAt DESC LIMIT :limit")
    fun observeRecentSearches(userId: String, limit: Int = 10): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE userId = :userId")
    suspend fun clearRecentSearches(userId: String)

    // --- Providers & Models ---
    @Query("SELECT * FROM providers ORDER BY priority ASC")
    fun observeProviders(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers ORDER BY priority ASC")
    suspend fun getAllProvidersOnce(): List<ProviderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: ProviderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProviders(providers: List<ProviderEntity>)

    @Query("UPDATE providers SET baseUrl = :baseUrl, updatedAt = :updatedAt WHERE id = :providerId")
    suspend fun updateProviderBaseUrl(providerId: String, baseUrl: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM models ORDER BY providerId ASC, creditsPerRequest ASC")
    fun observeModels(): Flow<List<ModelEntity>>

    @Query("SELECT * FROM models ORDER BY providerId ASC, creditsPerRequest ASC")
    suspend fun getAllModelsOnce(): List<ModelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModel(model: ModelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModels(models: List<ModelEntity>)

    // --- Usage Records ---
    @Query("SELECT * FROM usage_records WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    fun observeUsageRecords(userId: String): Flow<List<UsageRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageRecord(record: UsageRecordEntity)

    // --- Notifications ---
    @Query("SELECT * FROM notifications WHERE userId = :userId OR userId = 'ALL' ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE (userId = :userId OR userId = 'ALL') AND isRead = 0")
    fun observeUnreadNotificationsCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE (userId = :userId OR userId = 'ALL') AND isRead = 0")
    suspend fun getUnreadNotificationsCount(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    // --- Feature Flags & Audit Logs ---
    @Query("SELECT * FROM feature_flags ORDER BY name ASC")
    fun observeFeatureFlags(): Flow<List<FeatureFlagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeatureFlag(flag: FeatureFlagEntity)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT :limit")
    fun observeAuditLogs(limit: Int = 80): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    // --- Generated Images ---
    @Query("SELECT * FROM generated_images ORDER BY createdAt DESC")
    fun observeGeneratedImages(): Flow<List<GeneratedImageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedImage(image: GeneratedImageEntity)

    @Query("DELETE FROM generated_images WHERE id = :id")
    suspend fun deleteGeneratedImage(id: String)

    // --- Generated Videos ---
    @Query("SELECT * FROM generated_videos ORDER BY createdAt DESC")
    fun observeGeneratedVideos(): Flow<List<GeneratedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedVideo(video: GeneratedVideoEntity)

    @Query("DELETE FROM generated_videos WHERE id = :id")
    suspend fun deleteGeneratedVideo(id: String)
}
