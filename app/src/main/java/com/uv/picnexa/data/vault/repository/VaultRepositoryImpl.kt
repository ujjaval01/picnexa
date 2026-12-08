package com.uv.picnexa.data.vault.repository

import com.uv.picnexa.data.database.VaultDao
import com.uv.picnexa.data.database.VaultFolderEntity
import com.uv.picnexa.data.database.VaultFolderWithStatsRow
import com.uv.picnexa.data.database.VaultMediaEntity
import com.uv.picnexa.data.database.VaultSettingsEntity
import com.uv.picnexa.data.vault.crypto.VaultCryptoException
import com.uv.picnexa.data.vault.crypto.VaultCryptoManager
import com.uv.picnexa.data.vault.storage.InsufficientStorageException
import com.uv.picnexa.data.vault.storage.VaultStorageBackend
import com.uv.picnexa.domain.vault.model.AutoLockDuration
import com.uv.picnexa.domain.vault.model.CustomFolderDeleteStrategy
import com.uv.picnexa.domain.vault.model.VaultAuthResult
import com.uv.picnexa.domain.vault.model.VaultFolder
import com.uv.picnexa.domain.vault.model.VaultFolderType
import com.uv.picnexa.domain.vault.model.VaultImportCandidate
import com.uv.picnexa.domain.vault.model.VaultImportProgress
import com.uv.picnexa.domain.vault.model.VaultImportSummary
import com.uv.picnexa.domain.vault.model.VaultIntegrityReport
import com.uv.picnexa.domain.vault.model.VaultMedia
import com.uv.picnexa.domain.vault.model.VaultMediaType
import com.uv.picnexa.domain.vault.model.VaultSettings
import com.uv.picnexa.domain.vault.model.VaultSetupResult
import com.uv.picnexa.domain.vault.model.VaultStats
import com.uv.picnexa.domain.vault.repository.VaultRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKey

class VaultRepositoryImpl(
    private val vaultDao: VaultDao,
    private val cryptoManager: VaultCryptoManager,
    private val storageBackend: VaultStorageBackend,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : VaultRepository {

    companion object {
        private const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
        private const val EXTENDED_LOCKOUT_DURATION_MS = 120_000L
        private const val DEFAULT_PHOTOS_NAME = "Photos"
        private const val DEFAULT_VIDEOS_NAME = "Videos"
    }

    override fun observeSettings(): Flow<VaultSettings> {
        return vaultDao.observeSettings().map { entity ->
            entity?.toDomain() ?: VaultSettings()
        }
    }

    override suspend fun getSettings(): VaultSettings = withContext(ioDispatcher) {
        vaultDao.getSettings()?.toDomain() ?: VaultSettings()
    }

    override fun observeFolders(): Flow<List<VaultFolder>> {
        return vaultDao.observeFoldersWithStats().map { rows ->
            rows.map { it.toDomain() }
        }
    }

    override fun observeStats(): Flow<VaultStats> {
        return vaultDao.observeStats().map { row ->
            VaultStats(
                photoCount = row.photoCount,
                videoCount = row.videoCount,
                totalSizeBytes = row.totalSizeBytes
            )
        }
    }

    override fun observeMediaInFolder(folderId: String): Flow<List<VaultMedia>> {
        return vaultDao.observeMediaInFolder(folderId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getMediaById(mediaId: String): VaultMedia? = withContext(ioDispatcher) {
        vaultDao.getMediaById(mediaId)?.toDomain()
    }

    override suspend fun initializeVault(
        pin: String,
        enableBiometric: Boolean,
        biometricCipher: Cipher?,
        enableDeviceCredentialFallback: Boolean,
        preparedRecoveryKey: String?
    ): VaultSetupResult = withContext(ioDispatcher) {
        val existing = vaultDao.getSettings()
        if (existing?.isVaultInitialized == true) {
            throw IllegalStateException("Vault is already initialized")
        }

        val now = clock()
        val masterKey = cryptoManager.generateMasterKey()
        val recoveryKey = preparedRecoveryKey ?: cryptoManager.generateRecoveryKey()

        val pinSlot = cryptoManager.createPinSlot(pin, masterKey)
        val recoveryMetadata = cryptoManager.createRecoveryMetadata(recoveryKey, masterKey)

        val biometricWrapped = if (enableBiometric && biometricCipher != null) {
            cryptoManager.wrapMasterKeyWithAuthenticatedCipher(masterKey, biometricCipher)
        } else {
            null
        }

        val settingsEntity = VaultSettingsEntity(
            id = VaultSettingsEntity.SINGLETON_ID,
            isVaultInitialized = true,
            pinVerifier = pinSlot.verifierBase64,
            pinSalt = pinSlot.saltBase64,
            encryptedMasterKey = pinSlot.wrappedMasterKeyBase64,
            biometricEnabled = biometricWrapped != null,
            biometricWrappedMasterKey = biometricWrapped,
            deviceCredentialFallbackEnabled = enableDeviceCredentialFallback,
            autoLockDuration = AutoLockDuration.IMMEDIATE.name,
            recoveryMetadata = recoveryMetadata,
            failedAttempts = 0,
            lockoutUntilMillis = 0L,
            updatedAt = now
        )

        val defaultFolders = listOf(
            VaultFolderEntity(
                id = VaultRepository.DEFAULT_PHOTOS_FOLDER_ID,
                name = DEFAULT_PHOTOS_NAME,
                folderType = VaultFolderType.DEFAULT_PHOTOS,
                createdAt = now,
                updatedAt = now
            ),
            VaultFolderEntity(
                id = VaultRepository.DEFAULT_VIDEOS_FOLDER_ID,
                name = DEFAULT_VIDEOS_NAME,
                folderType = VaultFolderType.DEFAULT_VIDEOS,
                createdAt = now,
                updatedAt = now
            )
        )

        vaultDao.initializeVaultTransaction(settingsEntity, defaultFolders)
        VaultSetupResult(masterKey = masterKey, recoveryKey = recoveryKey)
    }

    override suspend fun verifyAndUnlockWithPin(pin: String): VaultAuthResult = withContext(ioDispatcher) {
        val settings = vaultDao.getSettings()
            ?: return@withContext VaultAuthResult.Error("Vault is not initialized")
        if (!settings.isVaultInitialized) {
            return@withContext VaultAuthResult.Error("Vault is not initialized")
        }

        val now = clock()
        if (settings.lockoutUntilMillis > now) {
            return@withContext VaultAuthResult.LockedOut(settings.lockoutUntilMillis)
        }

        val masterKey = cryptoManager.verifyPinAndUnwrapMasterKey(
            pin = pin,
            saltBase64 = settings.pinSalt,
            verifierBase64 = settings.pinVerifier,
            wrappedMasterKeyBase64 = settings.encryptedMasterKey
        )

        if (masterKey != null) {
            if (settings.failedAttempts > 0 || settings.lockoutUntilMillis > 0L) {
                vaultDao.updateAuthAttempts(0, 0L, now)
            }
            VaultAuthResult.Success(masterKey)
        } else {
            val newAttempts = settings.failedAttempts + 1
            val lockoutUntil = when {
                newAttempts >= MAX_ATTEMPTS_BEFORE_LOCKOUT * 2 -> now + EXTENDED_LOCKOUT_DURATION_MS
                newAttempts >= MAX_ATTEMPTS_BEFORE_LOCKOUT -> now + LOCKOUT_DURATION_MS
                else -> 0L
            }
            vaultDao.updateAuthAttempts(newAttempts, lockoutUntil, now)
            val remaining = (MAX_ATTEMPTS_BEFORE_LOCKOUT - (newAttempts % MAX_ATTEMPTS_BEFORE_LOCKOUT))
                .let { if (lockoutUntil > 0L) 0 else it }
            VaultAuthResult.InvalidPin(remainingAttempts = remaining, lockoutUntilMillis = lockoutUntil)
        }
    }

    override suspend fun prepareBiometricEnrollmentCipher(allowDeviceCredential: Boolean): Cipher? =
        withContext(ioDispatcher) {
            cryptoManager.prepareBiometricEncryptCipher(allowDeviceCredential)
        }

    override suspend fun prepareBiometricUnlockCipher(): Cipher? = withContext(ioDispatcher) {
        val settings = vaultDao.getSettings() ?: return@withContext null
        val wrapped = settings.biometricWrappedMasterKey ?: return@withContext null
        if (!settings.biometricEnabled) return@withContext null
        cryptoManager.prepareBiometricDecryptCipher(wrapped)
    }

    override suspend fun enableBiometric(
        masterKey: SecretKey,
        authenticatedEncryptCipher: Cipher,
        allowDeviceCredential: Boolean
    ) = withContext(ioDispatcher) {
        val wrapped = cryptoManager.wrapMasterKeyWithAuthenticatedCipher(masterKey, authenticatedEncryptCipher)
        val now = clock()
        vaultDao.updateBiometricConfig(enabled = true, wrappedKey = wrapped, updatedAt = now)
        vaultDao.updateDeviceCredentialFallback(enabled = allowDeviceCredential, updatedAt = now)
    }

    override suspend fun disableBiometric() = withContext(ioDispatcher) {
        cryptoManager.deleteBiometricKey()
        vaultDao.updateBiometricConfig(enabled = false, wrappedKey = null, updatedAt = clock())
    }

    override suspend fun setDeviceCredentialFallback(enabled: Boolean) = withContext(ioDispatcher) {
        vaultDao.updateDeviceCredentialFallback(enabled = enabled, updatedAt = clock())
    }

    override suspend fun unlockWithBiometricCipher(authenticatedDecryptCipher: Cipher): VaultAuthResult =
        withContext(ioDispatcher) {
            val settings = vaultDao.getSettings()
                ?: return@withContext VaultAuthResult.Error("Vault is not initialized")
            val wrapped = settings.biometricWrappedMasterKey
                ?: return@withContext VaultAuthResult.Error("Biometric unlock is not configured")

            val masterKey = cryptoManager.unwrapMasterKeyWithAuthenticatedCipher(wrapped, authenticatedDecryptCipher)
            if (masterKey != null) {
                vaultDao.updateAuthAttempts(0, 0L, clock())
                VaultAuthResult.Success(masterKey)
            } else {
                VaultAuthResult.Error("Biometric key invalidated or failed decryption. Unlock with PIN.")
            }
        }

    override suspend fun changePin(currentPin: String, newPin: String): VaultAuthResult =
        withContext(ioDispatcher) {
            val authResult = verifyAndUnlockWithPin(currentPin)
            if (authResult !is VaultAuthResult.Success) {
                return@withContext authResult
            }
            val newSlot = cryptoManager.createPinSlot(newPin, authResult.masterKey)
            vaultDao.updatePinSlot(
                salt = newSlot.saltBase64,
                verifier = newSlot.verifierBase64,
                encryptedMasterKey = newSlot.wrappedMasterKeyBase64,
                updatedAt = clock()
            )
            VaultAuthResult.Success(authResult.masterKey)
        }

    override suspend fun recoverWithKeyAndResetPin(
        recoveryKey: String,
        newPin: String
    ): VaultAuthResult = withContext(ioDispatcher) {
        val settings = vaultDao.getSettings()
            ?: return@withContext VaultAuthResult.Error("Vault is not initialized")
        val masterKey = cryptoManager.verifyRecoveryKeyAndUnwrapMasterKey(
            recoveryKey = recoveryKey,
            recoveryMetadataJson = settings.recoveryMetadata
        ) ?: return@withContext VaultAuthResult.Error("Invalid recovery key")

        val newSlot = cryptoManager.createPinSlot(newPin, masterKey)
        vaultDao.updatePinSlot(
            salt = newSlot.saltBase64,
            verifier = newSlot.verifierBase64,
            encryptedMasterKey = newSlot.wrappedMasterKeyBase64,
            updatedAt = clock()
        )
        VaultAuthResult.Success(masterKey)
    }

    override suspend fun regenerateRecoveryKey(currentPin: String): Result<String> =
        withContext(ioDispatcher) {
            when (val auth = verifyAndUnlockWithPin(currentPin)) {
                is VaultAuthResult.Success -> {
                    val newKey = cryptoManager.generateRecoveryKey()
                    val metadata = cryptoManager.createRecoveryMetadata(newKey, auth.masterKey)
                    vaultDao.updateRecoveryMetadata(metadata, clock())
                    Result.success(newKey)
                }
                is VaultAuthResult.InvalidPin -> Result.failure(IllegalArgumentException("Incorrect PIN"))
                is VaultAuthResult.LockedOut -> Result.failure(IllegalStateException("Vault is temporarily locked"))
                is VaultAuthResult.Error -> Result.failure(IllegalStateException(auth.message))
            }
        }

    override suspend fun setAutoLockDuration(duration: AutoLockDuration) = withContext(ioDispatcher) {
        vaultDao.updateAutoLockDuration(duration.name, clock())
    }

    override suspend fun createCustomFolder(name: String): Result<VaultFolder> = withContext(ioDispatcher) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Folder name cannot be empty"))
        }
        if (trimmed.length > 48) {
            return@withContext Result.failure(IllegalArgumentException("Folder name is too long"))
        }
        val existing = vaultDao.getFolderByNameIgnoreCase(trimmed)
        if (existing != null) {
            return@withContext Result.failure(IllegalArgumentException("A folder named \"$trimmed\" already exists"))
        }

        val now = clock()
        val entity = VaultFolderEntity(
            id = "custom_${UUID.randomUUID()}",
            name = trimmed,
            folderType = VaultFolderType.CUSTOM,
            createdAt = now,
            updatedAt = now
        )
        vaultDao.insertFolderIgnore(entity)
        Result.success(
            VaultFolder(
                id = entity.id,
                name = entity.name,
                folderType = entity.folderType,
                mediaCount = 0,
                totalSizeBytes = 0L,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun renameCustomFolder(folderId: String, newName: String): Result<Unit> =
        withContext(ioDispatcher) {
            val folder = vaultDao.getFolderById(folderId)
                ?: return@withContext Result.failure(IllegalArgumentException("Folder not found"))
            if (folder.folderType != VaultFolderType.CUSTOM) {
                return@withContext Result.failure(IllegalStateException("Default folders cannot be renamed"))
            }
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Folder name cannot be empty"))
            }
            val duplicate = vaultDao.getFolderByNameIgnoreCase(trimmed)
            if (duplicate != null && duplicate.id != folderId) {
                return@withContext Result.failure(IllegalArgumentException("A folder named \"$trimmed\" already exists"))
            }
            vaultDao.renameFolder(folderId, trimmed, clock())
            Result.success(Unit)
        }

    override suspend fun deleteCustomFolder(
        folderId: String,
        strategy: CustomFolderDeleteStrategy,
        targetFolderId: String?
    ): Result<Unit> = withContext(ioDispatcher) {
        val folder = vaultDao.getFolderById(folderId)
            ?: return@withContext Result.failure(IllegalArgumentException("Folder not found"))
        if (folder.folderType != VaultFolderType.CUSTOM) {
            return@withContext Result.failure(IllegalStateException("Default folders cannot be deleted"))
        }

        val items = vaultDao.getMediaInFolder(folderId)
        val now = clock()

        when (strategy) {
            CustomFolderDeleteStrategy.MOVE_TO_DEFAULTS -> {
                if (items.isNotEmpty()) {
                    vaultDao.moveMediaByTypeFromFolder(
                        sourceFolderId = folderId,
                        mediaType = VaultMediaType.PHOTO,
                        targetFolderId = VaultRepository.DEFAULT_PHOTOS_FOLDER_ID,
                        modifiedAt = now
                    )
                    vaultDao.moveMediaByTypeFromFolder(
                        sourceFolderId = folderId,
                        mediaType = VaultMediaType.VIDEO,
                        targetFolderId = VaultRepository.DEFAULT_VIDEOS_FOLDER_ID,
                        modifiedAt = now
                    )
                    vaultDao.touchFolder(VaultRepository.DEFAULT_PHOTOS_FOLDER_ID, now)
                    vaultDao.touchFolder(VaultRepository.DEFAULT_VIDEOS_FOLDER_ID, now)
                }
                vaultDao.deleteFolderById(folderId)
            }

            CustomFolderDeleteStrategy.MOVE_TO_TARGET_FOLDER -> {
                val destId = targetFolderId
                    ?: return@withContext Result.failure(IllegalArgumentException("Destination folder required"))
                if (destId == folderId) {
                    return@withContext Result.failure(IllegalArgumentException("Cannot move into the folder being deleted"))
                }
                vaultDao.getFolderById(destId)
                    ?: return@withContext Result.failure(IllegalArgumentException("Destination folder not found"))
                if (items.isNotEmpty()) {
                    vaultDao.moveAllMediaFromFolder(folderId, destId, now)
                    vaultDao.touchFolder(destId, now)
                }
                vaultDao.deleteFolderById(folderId)
            }

            CustomFolderDeleteStrategy.DELETE_ALL_MEDIA -> {
                if (items.isNotEmpty()) {
                    vaultDao.deleteMediaByFolderId(folderId)
                }
                vaultDao.deleteFolderById(folderId)
                items.forEach { entity ->
                    storageBackend.deleteEncryptedFiles(entity.toDomain())
                }
            }
        }
        Result.success(Unit)
    }

    override suspend fun importMedia(
        candidates: List<VaultImportCandidate>,
        destinationFolderId: String?,
        masterKey: SecretKey,
        onProgress: (VaultImportProgress) -> Unit,
        isCancelled: () -> Boolean
    ): VaultImportSummary = withContext(ioDispatcher) {
        if (destinationFolderId != null) {
            val folder = vaultDao.getFolderById(destinationFolderId)
            if (folder == null) {
                return@withContext VaultImportSummary(
                    importedItems = emptyList(),
                    successfulSourceUris = emptyList(),
                    skippedDuplicateCount = 0,
                    failedCount = candidates.size,
                    errorMessage = "Destination folder does not exist"
                )
            }
        }

        val imported = mutableListOf<VaultMedia>()
        val successfulUris = mutableListOf<String>()
        var skippedDuplicates = 0
        var failedCount = 0
        var lastError: String? = null

        candidates.forEachIndexed { index, candidate ->
            if (isCancelled()) {
                return@withContext VaultImportSummary(
                    importedItems = imported,
                    successfulSourceUris = successfulUris,
                    skippedDuplicateCount = skippedDuplicates,
                    failedCount = failedCount,
                    errorMessage = "Import cancelled"
                )
            }

            onProgress(
                VaultImportProgress(
                    currentIndex = index + 1,
                    totalCount = candidates.size,
                    currentFileName = candidate.displayName,
                    currentFileProgress = 0f
                )
            )

            val mediaId = UUID.randomUUID().toString()
            var committedFiles: VaultMedia? = null
            try {
                val metadata = storageBackend.readSourceMetadata(
                    uriString = candidate.sourceUri,
                    fallbackName = candidate.displayName,
                    fallbackMime = candidate.mimeType,
                    isVideo = candidate.isVideo
                )
                val targetFolderId = destinationFolderId ?: if (candidate.isVideo) {
                    VaultRepository.DEFAULT_VIDEOS_FOLDER_ID
                } else {
                    VaultRepository.DEFAULT_PHOTOS_FOLDER_ID
                }

                val encryptedFiles = storageBackend.encryptAndVerifyFromUri(
                    mediaId = mediaId,
                    sourceUriString = candidate.sourceUri,
                    isVideo = candidate.isVideo,
                    expectedSizeBytes = maxOf(candidate.fileSize, metadata.sizeBytes),
                    masterKey = masterKey,
                    onProgress = { fileProgress ->
                        onProgress(
                            VaultImportProgress(
                                currentIndex = index + 1,
                                totalCount = candidates.size,
                                currentFileName = metadata.displayName,
                                currentFileProgress = fileProgress
                            )
                        )
                    },
                    isCancelled = isCancelled
                )

                val isDuplicate = encryptedFiles.contentHash.isNotBlank() &&
                    vaultDao.existsByContentHash(encryptedFiles.contentHash)

                val now = clock()
                val entity = VaultMediaEntity(
                    id = mediaId,
                    folderId = targetFolderId,
                    encryptedFilePath = encryptedFiles.encryptedMediaFile.absolutePath,
                    originalFileName = metadata.displayName,
                    mimeType = metadata.mimeType,
                    mediaType = if (candidate.isVideo) VaultMediaType.VIDEO else VaultMediaType.PHOTO,
                    fileSize = encryptedFiles.plaintextBytes,
                    durationMs = maxOf(candidate.durationMs, metadata.durationMs),
                    width = metadata.width,
                    height = metadata.height,
                    isFavorite = false,
                    contentHash = encryptedFiles.contentHash,
                    encryptedThumbnailPath = encryptedFiles.encryptedThumbnailFile.absolutePath,
                    createdAt = now,
                    modifiedAt = now,
                    encryptionVersion = 1
                )

                if (isDuplicate) {
                    storageBackend.deleteEncryptedFiles(entity.toDomain())
                    skippedDuplicates++
                } else {
                    committedFiles = entity.toDomain()
                    vaultDao.insertMediaAndTouchFolder(entity, now)
                    imported.add(committedFiles)
                    successfulUris.add(candidate.sourceUri)
                }
            } catch (e: InsufficientStorageException) {
                committedFiles?.let { storageBackend.deleteEncryptedFiles(it) }
                failedCount++
                lastError = e.message ?: "Insufficient storage space"
                return@withContext VaultImportSummary(
                    importedItems = imported,
                    successfulSourceUris = successfulUris,
                    skippedDuplicateCount = skippedDuplicates,
                    failedCount = failedCount + (candidates.size - index - 1),
                    errorMessage = lastError
                )
            } catch (t: Throwable) {
                committedFiles?.let { storageBackend.deleteEncryptedFiles(it) }
                failedCount++
                lastError = t.message ?: "Failed to encrypt ${candidate.displayName}"
            }
        }

        VaultImportSummary(
            importedItems = imported,
            successfulSourceUris = successfulUris,
            skippedDuplicateCount = skippedDuplicates,
            failedCount = failedCount,
            errorMessage = lastError
        )
    }

    override suspend fun moveMediaToFolder(mediaIds: List<String>, targetFolderId: String): Result<Unit> =
        withContext(ioDispatcher) {
            if (mediaIds.isEmpty()) return@withContext Result.success(Unit)
            vaultDao.getFolderById(targetFolderId)
                ?: return@withContext Result.failure(IllegalArgumentException("Target folder not found"))
            val mediaItems = vaultDao.getMediaByIds(mediaIds)
            if (mediaItems.isEmpty()) return@withContext Result.success(Unit)

            val sourceFolders = mediaItems.map { it.folderId }.toSet()
            vaultDao.moveMediaAndTouchFolders(mediaIds, sourceFolders, targetFolderId, clock())
            Result.success(Unit)
        }

    override suspend fun toggleFavorite(mediaId: String): Result<Boolean> = withContext(ioDispatcher) {
        val item = vaultDao.getMediaById(mediaId)
            ?: return@withContext Result.failure(IllegalArgumentException("Media item not found"))
        val newFav = !item.isFavorite
        vaultDao.setFavorite(mediaId, newFav, clock())
        Result.success(newFav)
    }

    override suspend fun deleteVaultMedia(mediaIds: List<String>): Result<Unit> = withContext(ioDispatcher) {
        if (mediaIds.isEmpty()) return@withContext Result.success(Unit)
        val items = vaultDao.getMediaByIds(mediaIds)
        val folderIds = items.map { it.folderId }.toSet()
        vaultDao.deleteMediaByIds(mediaIds)
        val now = clock()
        folderIds.forEach { vaultDao.touchFolder(it, now) }
        items.forEach { entity ->
            storageBackend.deleteEncryptedFiles(entity.toDomain())
        }
        Result.success(Unit)
    }

    override suspend fun exportMediaToGallery(
        mediaIds: List<String>,
        masterKey: SecretKey,
        removeFromVaultAfterExport: Boolean
    ): Result<Int> = withContext(ioDispatcher) {
        val items = vaultDao.getMediaByIds(mediaIds)
        if (items.isEmpty()) return@withContext Result.success(0)

        var exportedCount = 0
        val exportedIds = mutableListOf<String>()
        try {
            for (entity in items) {
                storageBackend.exportToPublicGallery(entity.toDomain(), masterKey)
                exportedIds.add(entity.id)
                exportedCount++
            }
            if (removeFromVaultAfterExport && exportedIds.isNotEmpty()) {
                deleteVaultMedia(exportedIds)
            }
            Result.success(exportedCount)
        } catch (t: Throwable) {
            if (removeFromVaultAfterExport && exportedIds.isNotEmpty()) {
                deleteVaultMedia(exportedIds)
            }
            Result.failure(t)
        }
    }

    override suspend fun decryptThumbnailBytes(media: VaultMedia, masterKey: SecretKey): ByteArray? =
        withContext(ioDispatcher) {
            val file = storageBackend.resolveExistingMediaFile(media.encryptedThumbnailPath)
            if (!file.exists()) return@withContext null
            try {
                val bytes = cryptoManager.decryptFileToBytes(file, masterKey)
                if (bytes.isEmpty()) null else bytes
            } catch (_: VaultCryptoException) {
                null
            }
        }

    override suspend fun decryptPhotoBytes(media: VaultMedia, masterKey: SecretKey): ByteArray? =
        withContext(ioDispatcher) {
            val file = storageBackend.resolveExistingMediaFile(media.encryptedFilePath)
            if (!file.exists()) return@withContext null
            try {
                cryptoManager.decryptFileToBytes(file, masterKey)
            } catch (_: VaultCryptoException) {
                null
            }
        }

    override suspend fun verifyVaultIntegrity(masterKey: SecretKey): VaultIntegrityReport =
        withContext(ioDispatcher) {
            val all = vaultDao.getAllMedia()
            var valid = 0
            val corrupted = mutableListOf<String>()
            val missing = mutableListOf<String>()

            for (entity in all) {
                val file = storageBackend.resolveExistingMediaFile(entity.encryptedFilePath)
                if (!file.exists()) {
                    missing.add(entity.id)
                    continue
                }
                try {
                    cryptoManager.verifyEncryptedFile(file, masterKey)
                    valid++
                } catch (_: VaultCryptoException) {
                    corrupted.add(entity.id)
                }
            }
            VaultIntegrityReport(
                checkedCount = all.size,
                validCount = valid,
                corruptedIds = corrupted,
                missingIds = missing
            )
        }

    override suspend fun cleanupOrphanedTempFiles() = withContext(ioDispatcher) {
        storageBackend.cleanupOrphanedTempFiles()
    }

    private fun VaultSettingsEntity.toDomain(): VaultSettings = VaultSettings(
        isVaultInitialized = isVaultInitialized,
        biometricEnabled = biometricEnabled,
        deviceCredentialFallbackEnabled = deviceCredentialFallbackEnabled,
        autoLockDuration = AutoLockDuration.fromName(autoLockDuration),
        failedAttempts = failedAttempts,
        lockoutUntilMillis = lockoutUntilMillis,
        updatedAt = updatedAt
    )

    private fun VaultFolderWithStatsRow.toDomain(): VaultFolder = VaultFolder(
        id = id,
        name = name,
        folderType = folderType,
        mediaCount = mediaCount,
        totalSizeBytes = totalSizeBytes,
        coverMediaId = coverMediaId,
        coverThumbnailPath = coverThumbnailPath,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun VaultMediaEntity.toDomain(): VaultMedia = VaultMedia(
        id = id,
        folderId = folderId,
        encryptedFilePath = encryptedFilePath,
        originalFileName = originalFileName,
        mimeType = mimeType,
        mediaType = mediaType,
        fileSize = fileSize,
        durationMs = durationMs,
        width = width,
        height = height,
        isFavorite = isFavorite,
        contentHash = contentHash,
        encryptedThumbnailPath = encryptedThumbnailPath,
        createdAt = createdAt,
        modifiedAt = modifiedAt,
        encryptionVersion = encryptionVersion
    )
}
