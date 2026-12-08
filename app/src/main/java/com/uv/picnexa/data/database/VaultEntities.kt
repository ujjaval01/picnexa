package com.uv.picnexa.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.uv.picnexa.domain.vault.model.VaultFolderType
import com.uv.picnexa.domain.vault.model.VaultMediaType

@Entity(tableName = "vault_settings")
data class VaultSettingsEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val isVaultInitialized: Boolean = false,
    val pinVerifier: String = "",
    val pinSalt: String = "",
    val encryptedMasterKey: String = "",
    val biometricEnabled: Boolean = false,
    val biometricWrappedMasterKey: String? = null,
    val deviceCredentialFallbackEnabled: Boolean = false,
    val autoLockDuration: String = "IMMEDIATE",
    val recoveryMetadata: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val updatedAt: Long = 0L
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "vault_folders",
    indices = [
        Index(value = ["folderType"]),
        Index(value = ["name"], unique = false)
    ]
)
data class VaultFolderEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val folderType: VaultFolderType,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "vault_media",
    foreignKeys = [
        ForeignKey(
            entity = VaultFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["mediaType"]),
        Index(value = ["contentHash"]),
        Index(value = ["createdAt"])
    ]
)
data class VaultMediaEntity(
    @PrimaryKey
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

data class VaultFolderWithStatsRow(
    val id: String,
    val name: String,
    val folderType: VaultFolderType,
    val createdAt: Long,
    val updatedAt: Long,
    val mediaCount: Int,
    val totalSizeBytes: Long,
    val coverMediaId: String?,
    val coverThumbnailPath: String?
)

data class VaultStatsRow(
    val photoCount: Int,
    val videoCount: Int,
    val totalSizeBytes: Long
)

class VaultConverters {
    @TypeConverter
    fun fromFolderType(type: VaultFolderType): String = type.name

    @TypeConverter
    fun toFolderType(value: String): VaultFolderType =
        VaultFolderType.entries.firstOrNull { it.name == value } ?: VaultFolderType.CUSTOM

    @TypeConverter
    fun fromMediaType(type: VaultMediaType): String = type.name

    @TypeConverter
    fun toMediaType(value: String): VaultMediaType =
        VaultMediaType.entries.firstOrNull { it.name == value } ?: VaultMediaType.PHOTO
}
