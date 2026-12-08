package com.uv.picnexa.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.uv.picnexa.domain.vault.model.VaultMediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    // Settings
    @Query("SELECT * FROM vault_settings WHERE id = ${VaultSettingsEntity.SINGLETON_ID} LIMIT 1")
    fun observeSettings(): Flow<VaultSettingsEntity?>

    @Query("SELECT * FROM vault_settings WHERE id = ${VaultSettingsEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getSettings(): VaultSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: VaultSettingsEntity)

    @Query("UPDATE vault_settings SET failedAttempts = :attempts, lockoutUntilMillis = :lockoutUntil, updatedAt = :updatedAt WHERE id = ${VaultSettingsEntity.SINGLETON_ID}")
    suspend fun updateAuthAttempts(attempts: Int, lockoutUntil: Long, updatedAt: Long)

    @Query("UPDATE vault_settings SET autoLockDuration = :duration, updatedAt = :updatedAt WHERE id = ${VaultSettingsEntity.SINGLETON_ID}")
    suspend fun updateAutoLockDuration(duration: String, updatedAt: Long)

    @Query("UPDATE vault_settings SET biometricEnabled = :enabled, biometricWrappedMasterKey = :wrappedKey, updatedAt = :updatedAt WHERE id = ${VaultSettingsEntity.SINGLETON_ID}")
    suspend fun updateBiometricConfig(enabled: Boolean, wrappedKey: String?, updatedAt: Long)

    @Query("UPDATE vault_settings SET deviceCredentialFallbackEnabled = :enabled, updatedAt = :updatedAt WHERE id = ${VaultSettingsEntity.SINGLETON_ID}")
    suspend fun updateDeviceCredentialFallback(enabled: Boolean, updatedAt: Long)

    @Query("UPDATE vault_settings SET pinSalt = :salt, pinVerifier = :verifier, encryptedMasterKey = :encryptedMasterKey, failedAttempts = 0, lockoutUntilMillis = 0, updatedAt = :updatedAt WHERE id = ${VaultSettingsEntity.SINGLETON_ID}")
    suspend fun updatePinSlot(salt: String, verifier: String, encryptedMasterKey: String, updatedAt: Long)

    @Query("UPDATE vault_settings SET recoveryMetadata = :recoveryMetadata, updatedAt = :updatedAt WHERE id = ${VaultSettingsEntity.SINGLETON_ID}")
    suspend fun updateRecoveryMetadata(recoveryMetadata: String, updatedAt: Long)

    // Folders
    @Query(
        """
        SELECT f.id, f.name, f.folderType, f.createdAt, f.updatedAt,
               COUNT(m.id) AS mediaCount,
               COALESCE(SUM(m.fileSize), 0) AS totalSizeBytes,
               (SELECT vm.id FROM vault_media vm WHERE vm.folderId = f.id ORDER BY vm.createdAt DESC LIMIT 1) AS coverMediaId,
               (SELECT vm.encryptedThumbnailPath FROM vault_media vm WHERE vm.folderId = f.id ORDER BY vm.createdAt DESC LIMIT 1) AS coverThumbnailPath
        FROM vault_folders f
        LEFT JOIN vault_media m ON m.folderId = f.id
        GROUP BY f.id
        ORDER BY CASE f.folderType
            WHEN 'DEFAULT_PHOTOS' THEN 0
            WHEN 'DEFAULT_VIDEOS' THEN 1
            ELSE 2
        END, f.createdAt ASC
        """
    )
    fun observeFoldersWithStats(): Flow<List<VaultFolderWithStatsRow>>

    @Query("SELECT * FROM vault_folders WHERE id = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: String): VaultFolderEntity?

    @Query("SELECT * FROM vault_folders WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getFolderByNameIgnoreCase(name: String): VaultFolderEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderIgnore(folder: VaultFolderEntity): Long

    @Query("UPDATE vault_folders SET name = :newName, updatedAt = :updatedAt WHERE id = :folderId")
    suspend fun renameFolder(folderId: String, newName: String, updatedAt: Long)

    @Query("UPDATE vault_folders SET updatedAt = :updatedAt WHERE id = :folderId")
    suspend fun touchFolder(folderId: String, updatedAt: Long)

    @Query("DELETE FROM vault_folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: String)

    @Query("SELECT COUNT(*) FROM vault_folders")
    suspend fun getFolderCount(): Int

    // Media
    @Query(
        """
        SELECT COUNT(CASE WHEN mediaType = 'PHOTO' THEN 1 END) AS photoCount,
               COUNT(CASE WHEN mediaType = 'VIDEO' THEN 1 END) AS videoCount,
               COALESCE(SUM(fileSize), 0) AS totalSizeBytes
        FROM vault_media
        """
    )
    fun observeStats(): Flow<VaultStatsRow>

    @Query("SELECT * FROM vault_media WHERE folderId = :folderId ORDER BY createdAt DESC")
    fun observeMediaInFolder(folderId: String): Flow<List<VaultMediaEntity>>

    @Query("SELECT * FROM vault_media WHERE folderId = :folderId")
    suspend fun getMediaInFolder(folderId: String): List<VaultMediaEntity>

    @Query("SELECT * FROM vault_media")
    suspend fun getAllMedia(): List<VaultMediaEntity>

    @Query("SELECT * FROM vault_media WHERE id = :mediaId LIMIT 1")
    suspend fun getMediaById(mediaId: String): VaultMediaEntity?

    @Query("SELECT * FROM vault_media WHERE id IN (:mediaIds)")
    suspend fun getMediaByIds(mediaIds: List<String>): List<VaultMediaEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM vault_media WHERE contentHash = :contentHash AND contentHash != '')")
    suspend fun existsByContentHash(contentHash: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMedia(media: VaultMediaEntity)

    @Query("UPDATE vault_media SET folderId = :targetFolderId, modifiedAt = :modifiedAt WHERE id IN (:mediaIds)")
    suspend fun moveMediaToFolder(mediaIds: List<String>, targetFolderId: String, modifiedAt: Long)

    @Query("UPDATE vault_media SET folderId = :targetFolderId, modifiedAt = :modifiedAt WHERE folderId = :sourceFolderId AND mediaType = :mediaType")
    suspend fun moveMediaByTypeFromFolder(
        sourceFolderId: String,
        mediaType: VaultMediaType,
        targetFolderId: String,
        modifiedAt: Long
    )

    @Query("UPDATE vault_media SET folderId = :targetFolderId, modifiedAt = :modifiedAt WHERE folderId = :sourceFolderId")
    suspend fun moveAllMediaFromFolder(sourceFolderId: String, targetFolderId: String, modifiedAt: Long)

    @Query("UPDATE vault_media SET isFavorite = :isFavorite, modifiedAt = :modifiedAt WHERE id = :mediaId")
    suspend fun setFavorite(mediaId: String, isFavorite: Boolean, modifiedAt: Long)

    @Query("DELETE FROM vault_media WHERE id IN (:mediaIds)")
    suspend fun deleteMediaByIds(mediaIds: List<String>)

    @Query("DELETE FROM vault_media WHERE folderId = :folderId")
    suspend fun deleteMediaByFolderId(folderId: String)

    // Transactional helpers
    @Transaction
    suspend fun initializeVaultTransaction(
        settings: VaultSettingsEntity,
        defaultFolders: List<VaultFolderEntity>
    ) {
        upsertSettings(settings)
        defaultFolders.forEach { folder ->
            insertFolderIgnore(folder)
        }
    }

    @Transaction
    suspend fun insertMediaAndTouchFolder(media: VaultMediaEntity, now: Long) {
        insertMedia(media)
        touchFolder(media.folderId, now)
    }

    @Transaction
    suspend fun moveMediaAndTouchFolders(
        mediaIds: List<String>,
        sourceFolderIds: Set<String>,
        targetFolderId: String,
        now: Long
    ) {
        if (mediaIds.isEmpty()) return
        moveMediaToFolder(mediaIds, targetFolderId, now)
        touchFolder(targetFolderId, now)
        sourceFolderIds.forEach { srcId ->
            if (srcId != targetFolderId) {
                touchFolder(srcId, now)
            }
        }
    }
}
