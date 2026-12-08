package com.uv.picnexa.domain.vault.model

import javax.crypto.SecretKey

enum class VaultFolderType {
    DEFAULT_PHOTOS,
    DEFAULT_VIDEOS,
    CUSTOM
}

enum class VaultMediaType {
    PHOTO,
    VIDEO
}

enum class AutoLockDuration(val millis: Long, val label: String) {
    IMMEDIATE(0L, "Immediately"),
    THIRTY_SECONDS(30_000L, "30 seconds"),
    ONE_MINUTE(60_000L, "1 minute"),
    FIVE_MINUTES(300_000L, "5 minutes");

    companion object {
        fun fromName(name: String?): AutoLockDuration {
            return entries.firstOrNull { it.name == name } ?: IMMEDIATE
        }
    }
}

data class VaultSettings(
    val isVaultInitialized: Boolean = false,
    val biometricEnabled: Boolean = false,
    val deviceCredentialFallbackEnabled: Boolean = false,
    val autoLockDuration: AutoLockDuration = AutoLockDuration.IMMEDIATE,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val updatedAt: Long = 0L
)

data class VaultFolder(
    val id: String,
    val name: String,
    val folderType: VaultFolderType,
    val mediaCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val coverMediaId: String? = null,
    val coverThumbnailPath: String? = null,
    val createdAt: Long,
    val updatedAt: Long
) {
    val isDefault: Boolean
        get() = folderType == VaultFolderType.DEFAULT_PHOTOS || folderType == VaultFolderType.DEFAULT_VIDEOS
}

data class VaultMedia(
    val id: String,
    val folderId: String,
    val encryptedFilePath: String,
    val originalFileName: String,
    val mimeType: String,
    val mediaType: VaultMediaType,
    val fileSize: Long,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val isFavorite: Boolean = false,
    val contentHash: String = "",
    val encryptedThumbnailPath: String,
    val createdAt: Long,
    val modifiedAt: Long,
    val encryptionVersion: Int = 1
)

data class VaultStats(
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val totalSizeBytes: Long = 0L
)

data class VaultImportCandidate(
    val sourceUri: String,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val fileSize: Long = 0L,
    val durationMs: Long = 0L
)

data class VaultImportProgress(
    val currentIndex: Int,
    val totalCount: Int,
    val currentFileName: String,
    val currentFileProgress: Float = 0f
)

data class VaultImportSummary(
    val importedItems: List<VaultMedia>,
    val successfulSourceUris: List<String>,
    val skippedDuplicateCount: Int,
    val failedCount: Int,
    val errorMessage: String? = null
)

sealed class VaultAuthResult {
    data class Success(val masterKey: SecretKey) : VaultAuthResult()
    data class InvalidPin(val remainingAttempts: Int, val lockoutUntilMillis: Long) : VaultAuthResult()
    data class LockedOut(val lockoutUntilMillis: Long) : VaultAuthResult()
    data class Error(val message: String) : VaultAuthResult()
}

data class VaultSetupResult(
    val masterKey: SecretKey,
    val recoveryKey: String
)

enum class CustomFolderDeleteStrategy {
    MOVE_TO_DEFAULTS,
    MOVE_TO_TARGET_FOLDER,
    DELETE_ALL_MEDIA
}

data class VaultIntegrityReport(
    val checkedCount: Int,
    val validCount: Int,
    val corruptedIds: List<String>,
    val missingIds: List<String>
)
