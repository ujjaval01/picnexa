package com.uv.picnexa.domain.vault.repository

import com.uv.picnexa.domain.vault.model.AutoLockDuration
import com.uv.picnexa.domain.vault.model.CustomFolderDeleteStrategy
import com.uv.picnexa.domain.vault.model.VaultAuthResult
import com.uv.picnexa.domain.vault.model.VaultFolder
import com.uv.picnexa.domain.vault.model.VaultImportCandidate
import com.uv.picnexa.domain.vault.model.VaultImportProgress
import com.uv.picnexa.domain.vault.model.VaultImportSummary
import com.uv.picnexa.domain.vault.model.VaultIntegrityReport
import com.uv.picnexa.domain.vault.model.VaultMedia
import com.uv.picnexa.domain.vault.model.VaultSettings
import com.uv.picnexa.domain.vault.model.VaultSetupResult
import com.uv.picnexa.domain.vault.model.VaultStats
import kotlinx.coroutines.flow.Flow
import javax.crypto.Cipher
import javax.crypto.SecretKey

interface VaultRepository {

    companion object {
        const val DEFAULT_PHOTOS_FOLDER_ID = "default_photos"
        const val DEFAULT_VIDEOS_FOLDER_ID = "default_videos"
    }

    fun observeSettings(): Flow<VaultSettings>
    suspend fun getSettings(): VaultSettings

    fun observeFolders(): Flow<List<VaultFolder>>
    fun observeStats(): Flow<VaultStats>
    fun observeMediaInFolder(folderId: String): Flow<List<VaultMedia>>
    suspend fun getMediaById(mediaId: String): VaultMedia?

    /**
     * Initializes the vault for the very first time:
     * generates VMK, wraps it under PIN + Recovery slots (and optional Biometric Cipher),
     * persists VaultSettings, and creates the two default folders (Photos, Videos) once.
     */
    suspend fun initializeVault(
        pin: String,
        enableBiometric: Boolean,
        biometricCipher: Cipher?,
        enableDeviceCredentialFallback: Boolean,
        preparedRecoveryKey: String? = null
    ): VaultSetupResult

    suspend fun verifyAndUnlockWithPin(pin: String): VaultAuthResult

    /**
     * Prepares a Keystore Cipher in ENCRYPT_MODE for enrolling biometric wrap.
     */
    suspend fun prepareBiometricEnrollmentCipher(allowDeviceCredential: Boolean): Cipher?

    /**
     * Prepares a Keystore Cipher in DECRYPT_MODE for biometric unlock.
     */
    suspend fun prepareBiometricUnlockCipher(): Cipher?

    suspend fun enableBiometric(masterKey: SecretKey, authenticatedEncryptCipher: Cipher, allowDeviceCredential: Boolean)
    suspend fun disableBiometric()
    suspend fun setDeviceCredentialFallback(enabled: Boolean)
    suspend fun unlockWithBiometricCipher(authenticatedDecryptCipher: Cipher): VaultAuthResult

    suspend fun changePin(currentPin: String, newPin: String): VaultAuthResult
    suspend fun recoverWithKeyAndResetPin(recoveryKey: String, newPin: String): VaultAuthResult
    suspend fun regenerateRecoveryKey(currentPin: String): Result<String>

    suspend fun setAutoLockDuration(duration: AutoLockDuration)

    // Folder management
    suspend fun createCustomFolder(name: String): Result<VaultFolder>
    suspend fun renameCustomFolder(folderId: String, newName: String): Result<Unit>
    suspend fun deleteCustomFolder(
        folderId: String,
        strategy: CustomFolderDeleteStrategy,
        targetFolderId: String? = null
    ): Result<Unit>

    // Media operations
    suspend fun importMedia(
        candidates: List<VaultImportCandidate>,
        destinationFolderId: String?, // null = auto-route Photos->Photos, Videos->Videos
        masterKey: SecretKey,
        onProgress: (VaultImportProgress) -> Unit,
        isCancelled: () -> Boolean
    ): VaultImportSummary

    suspend fun moveMediaToFolder(mediaIds: List<String>, targetFolderId: String): Result<Unit>
    suspend fun toggleFavorite(mediaId: String): Result<Boolean>
    suspend fun deleteVaultMedia(mediaIds: List<String>): Result<Unit>
    suspend fun exportMediaToGallery(
        mediaIds: List<String>,
        masterKey: SecretKey,
        removeFromVaultAfterExport: Boolean
    ): Result<Int>

    suspend fun decryptThumbnailBytes(media: VaultMedia, masterKey: SecretKey): ByteArray?
    suspend fun decryptPhotoBytes(media: VaultMedia, masterKey: SecretKey): ByteArray?

    suspend fun verifyVaultIntegrity(masterKey: SecretKey): VaultIntegrityReport
    suspend fun cleanupOrphanedTempFiles()
}
