package com.uv.picnexa.vault

import com.uv.picnexa.data.database.VaultDao
import com.uv.picnexa.data.database.VaultFolderEntity
import com.uv.picnexa.data.database.VaultFolderWithStatsRow
import com.uv.picnexa.data.database.VaultMediaEntity
import com.uv.picnexa.data.database.VaultSettingsEntity
import com.uv.picnexa.data.database.VaultStatsRow
import com.uv.picnexa.domain.vault.model.VaultFolderType
import com.uv.picnexa.domain.vault.model.VaultMediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Stateful in-memory VaultDao preserving data across simulated app restarts
 * (new VaultRepositoryImpl instances) while enforcing foreign-key & uniqueness rules.
 */
class FakeVaultDao : VaultDao {

    private val settingsFlow = MutableStateFlow<VaultSettingsEntity?>(null)
    private val foldersFlow = MutableStateFlow<List<VaultFolderEntity>>(emptyList())
    private val mediaFlow = MutableStateFlow<List<VaultMediaEntity>>(emptyList())

    override fun observeSettings(): Flow<VaultSettingsEntity?> = settingsFlow

    override suspend fun getSettings(): VaultSettingsEntity? = settingsFlow.value

    override suspend fun upsertSettings(settings: VaultSettingsEntity) {
        settingsFlow.value = settings
    }

    override suspend fun updateAuthAttempts(attempts: Int, lockoutUntil: Long, updatedAt: Long) {
        settingsFlow.value = settingsFlow.value?.copy(
            failedAttempts = attempts,
            lockoutUntilMillis = lockoutUntil,
            updatedAt = updatedAt
        )
    }

    override suspend fun updateAutoLockDuration(duration: String, updatedAt: Long) {
        settingsFlow.value = settingsFlow.value?.copy(
            autoLockDuration = duration,
            updatedAt = updatedAt
        )
    }

    override suspend fun updateBiometricConfig(enabled: Boolean, wrappedKey: String?, updatedAt: Long) {
        settingsFlow.value = settingsFlow.value?.copy(
            biometricEnabled = enabled,
            biometricWrappedMasterKey = wrappedKey,
            updatedAt = updatedAt
        )
    }

    override suspend fun updateDeviceCredentialFallback(enabled: Boolean, updatedAt: Long) {
        settingsFlow.value = settingsFlow.value?.copy(
            deviceCredentialFallbackEnabled = enabled,
            updatedAt = updatedAt
        )
    }

    override suspend fun updatePinSlot(
        salt: String,
        verifier: String,
        encryptedMasterKey: String,
        updatedAt: Long
    ) {
        settingsFlow.value = settingsFlow.value?.copy(
            pinSalt = salt,
            pinVerifier = verifier,
            encryptedMasterKey = encryptedMasterKey,
            failedAttempts = 0,
            lockoutUntilMillis = 0L,
            updatedAt = updatedAt
        )
    }

    override suspend fun updateRecoveryMetadata(recoveryMetadata: String, updatedAt: Long) {
        settingsFlow.value = settingsFlow.value?.copy(
            recoveryMetadata = recoveryMetadata,
            updatedAt = updatedAt
        )
    }

    override fun observeFoldersWithStats(): Flow<List<VaultFolderWithStatsRow>> {
        return combine(foldersFlow, mediaFlow) { folders, media ->
            folders
                .sortedWith(
                    compareBy<VaultFolderEntity>(
                        {
                            when (it.folderType) {
                                VaultFolderType.DEFAULT_PHOTOS -> 0
                                VaultFolderType.DEFAULT_VIDEOS -> 1
                                VaultFolderType.CUSTOM -> 2
                            }
                        },
                        { it.createdAt }
                    )
                )
                .map { f ->
                    val folderMedia = media.filter { it.folderId == f.id }.sortedByDescending { it.createdAt }
                    val cover = folderMedia.firstOrNull()
                    VaultFolderWithStatsRow(
                        id = f.id,
                        name = f.name,
                        folderType = f.folderType,
                        createdAt = f.createdAt,
                        updatedAt = f.updatedAt,
                        mediaCount = folderMedia.size,
                        totalSizeBytes = folderMedia.sumOf { it.fileSize },
                        coverMediaId = cover?.id,
                        coverThumbnailPath = cover?.encryptedThumbnailPath
                    )
                }
        }
    }

    override suspend fun getFolderById(folderId: String): VaultFolderEntity? =
        foldersFlow.value.firstOrNull { it.id == folderId }

    override suspend fun getFolderByNameIgnoreCase(name: String): VaultFolderEntity? =
        foldersFlow.value.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }

    override suspend fun insertFolderIgnore(folder: VaultFolderEntity): Long {
        if (foldersFlow.value.any { it.id == folder.id }) return -1L
        foldersFlow.value = foldersFlow.value + folder
        return 1L
    }

    override suspend fun renameFolder(folderId: String, newName: String, updatedAt: Long) {
        foldersFlow.value = foldersFlow.value.map {
            if (it.id == folderId) it.copy(name = newName, updatedAt = updatedAt) else it
        }
    }

    override suspend fun touchFolder(folderId: String, updatedAt: Long) {
        foldersFlow.value = foldersFlow.value.map {
            if (it.id == folderId) it.copy(updatedAt = updatedAt) else it
        }
    }

    override suspend fun deleteFolderById(folderId: String) {
        // Enforce ForeignKey.RESTRICT like Room/SQLite
        check(mediaFlow.value.none { it.folderId == folderId }) {
            "FOREIGN KEY constraint failed: folder $folderId still contains media"
        }
        foldersFlow.value = foldersFlow.value.filterNot { it.id == folderId }
    }

    override suspend fun getFolderCount(): Int = foldersFlow.value.size

    override fun observeStats(): Flow<VaultStatsRow> {
        return mediaFlow.map { list ->
            VaultStatsRow(
                photoCount = list.count { it.mediaType == VaultMediaType.PHOTO },
                videoCount = list.count { it.mediaType == VaultMediaType.VIDEO },
                totalSizeBytes = list.sumOf { it.fileSize }
            )
        }
    }

    override fun observeMediaInFolder(folderId: String): Flow<List<VaultMediaEntity>> {
        return mediaFlow.map { list ->
            list.filter { it.folderId == folderId }.sortedByDescending { it.createdAt }
        }
    }

    override suspend fun getMediaInFolder(folderId: String): List<VaultMediaEntity> =
        mediaFlow.value.filter { it.folderId == folderId }

    override suspend fun getAllMedia(): List<VaultMediaEntity> = mediaFlow.value

    override suspend fun getMediaById(mediaId: String): VaultMediaEntity? =
        mediaFlow.value.firstOrNull { it.id == mediaId }

    override suspend fun getMediaByIds(mediaIds: List<String>): List<VaultMediaEntity> =
        mediaFlow.value.filter { it.id in mediaIds }

    override suspend fun existsByContentHash(contentHash: String): Boolean =
        contentHash.isNotBlank() && mediaFlow.value.any { it.contentHash == contentHash }

    override suspend fun insertMedia(media: VaultMediaEntity) {
        check(foldersFlow.value.any { it.id == media.folderId }) {
            "FOREIGN KEY constraint failed: missing folder ${media.folderId}"
        }
        mediaFlow.value = mediaFlow.value + media
    }

    override suspend fun moveMediaToFolder(mediaIds: List<String>, targetFolderId: String, modifiedAt: Long) {
        check(foldersFlow.value.any { it.id == targetFolderId })
        mediaFlow.value = mediaFlow.value.map {
            if (it.id in mediaIds) it.copy(folderId = targetFolderId, modifiedAt = modifiedAt) else it
        }
    }

    override suspend fun moveMediaByTypeFromFolder(
        sourceFolderId: String,
        mediaType: VaultMediaType,
        targetFolderId: String,
        modifiedAt: Long
    ) {
        mediaFlow.value = mediaFlow.value.map {
            if (it.folderId == sourceFolderId && it.mediaType == mediaType) {
                it.copy(folderId = targetFolderId, modifiedAt = modifiedAt)
            } else it
        }
    }

    override suspend fun moveAllMediaFromFolder(sourceFolderId: String, targetFolderId: String, modifiedAt: Long) {
        mediaFlow.value = mediaFlow.value.map {
            if (it.folderId == sourceFolderId) it.copy(folderId = targetFolderId, modifiedAt = modifiedAt) else it
        }
    }

    override suspend fun setFavorite(mediaId: String, isFavorite: Boolean, modifiedAt: Long) {
        mediaFlow.value = mediaFlow.value.map {
            if (it.id == mediaId) it.copy(isFavorite = isFavorite, modifiedAt = modifiedAt) else it
        }
    }

    override suspend fun deleteMediaByIds(mediaIds: List<String>) {
        mediaFlow.value = mediaFlow.value.filterNot { it.id in mediaIds }
    }

    override suspend fun deleteMediaByFolderId(folderId: String) {
        mediaFlow.value = mediaFlow.value.filterNot { it.folderId == folderId }
    }
}
