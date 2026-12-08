package com.uv.picnexa.data.vault.storage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.uv.picnexa.data.vault.crypto.VaultCryptoException
import com.uv.picnexa.data.vault.crypto.VaultCryptoManager
import com.uv.picnexa.domain.vault.model.VaultMedia
import com.uv.picnexa.domain.vault.model.VaultMediaType
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.crypto.SecretKey

class InsufficientStorageException(message: String) : IOException(message)

data class SourceMediaMetadata(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

interface VaultStorageBackend {
    fun getMediaFile(mediaId: String): File
    fun getThumbnailFile(mediaId: String): File
    fun resolveExistingMediaFile(encryptedFilePath: String): File
    fun readSourceMetadata(uriString: String, fallbackName: String, fallbackMime: String, isVideo: Boolean): SourceMediaMetadata
    fun encryptAndVerifyFromUri(
        mediaId: String,
        sourceUriString: String,
        isVideo: Boolean,
        expectedSizeBytes: Long,
        masterKey: SecretKey,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean
    ): VaultStorageManager.EncryptedImportFiles
    fun deleteEncryptedFiles(media: VaultMedia)
    fun cleanupOrphanedTempFiles()
    fun exportToPublicGallery(media: VaultMedia, masterKey: SecretKey): String
}

class VaultStorageManager(
    private val context: Context,
    private val cryptoManager: VaultCryptoManager
) : VaultStorageBackend {

    companion object {
        private const val VAULT_ROOT_DIR = "vault"
        private const val VAULT_MEDIA_DIR = "media"
        private const val VAULT_THUMBS_DIR = "thumbs"
        private const val TEMP_SUFFIX = ".tmp"
        private const val MEDIA_EXT = ".pxv"
        private const val THUMB_EXT = ".pxt"
        private const val THUMB_MAX_DIM = 360
        private const val MIN_FREE_SPACE_BUFFER_BYTES = 16L * 1024 * 1024 // 16 MB safety margin
    }

    val vaultRootDir: File
        get() = File(context.filesDir, VAULT_ROOT_DIR).apply { mkdirs() }

    val mediaDir: File
        get() = File(vaultRootDir, VAULT_MEDIA_DIR).apply { mkdirs() }

    val thumbsDir: File
        get() = File(vaultRootDir, VAULT_THUMBS_DIR).apply { mkdirs() }

    override fun getMediaFile(mediaId: String): File = File(mediaDir, "$mediaId$MEDIA_EXT")
    override fun getThumbnailFile(mediaId: String): File = File(thumbsDir, "$mediaId$THUMB_EXT")

    override fun resolveExistingMediaFile(encryptedFilePath: String): File = File(encryptedFilePath)

    fun availableInternalBytes(): Long {
        val stat = StatFs(vaultRootDir.absolutePath)
        return stat.availableBytes
    }

    fun ensureSufficientStorage(requiredBytes: Long) {
        val needed = (requiredBytes.coerceAtLeast(0L)) + MIN_FREE_SPACE_BUFFER_BYTES
        val available = availableInternalBytes()
        if (available < needed) {
            throw InsufficientStorageException(
                "Insufficient storage space. Need ${needed / (1024 * 1024)} MB, only ${available / (1024 * 1024)} MB available."
            )
        }
    }

    override fun readSourceMetadata(uriString: String, fallbackName: String, fallbackMime: String, isVideo: Boolean): SourceMediaMetadata {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        var name = fallbackName
        var size = 0L
        val mime = resolver.getType(uri) ?: fallbackMime

        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx != -1) name = cursor.getString(nameIdx) ?: name
                        if (sizeIdx != -1) size = cursor.getLong(sizeIdx)
                    }
                }
        } catch (_: Exception) {
        }

        if (size <= 0L) {
            try {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) size = afd.length
                }
            } catch (_: Exception) {
            }
        }

        var width = 0
        var height = 0
        var durationMs = 0L

        if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        } else {
            try {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
                width = options.outWidth.coerceAtLeast(0)
                height = options.outHeight.coerceAtLeast(0)
            } catch (_: Exception) {
            }
        }

        return SourceMediaMetadata(
            displayName = name,
            mimeType = mime,
            sizeBytes = size,
            durationMs = durationMs,
            width = width,
            height = height
        )
    }

    data class EncryptedImportFiles(
        val encryptedMediaFile: File,
        val encryptedThumbnailFile: File,
        val plaintextBytes: Long,
        val contentHash: String
    )

    /**
     * Atomically encrypts [sourceUri] and its thumbnail into private internal storage,
     * verifies the encrypted file integrity chunk-by-chunk, and renames `.tmp` files only
     * after verification passes. Cleans up all temp files on any failure or cancellation.
     */
    override fun encryptAndVerifyFromUri(
        mediaId: String,
        sourceUriString: String,
        isVideo: Boolean,
        expectedSizeBytes: Long,
        masterKey: SecretKey,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean
    ): EncryptedImportFiles {
        val sourceUri = Uri.parse(sourceUriString)
        ensureSufficientStorage(expectedSizeBytes)

        val finalMediaFile = getMediaFile(mediaId)
        val finalThumbFile = getThumbnailFile(mediaId)
        if (finalMediaFile.exists() || finalThumbFile.exists()) {
            throw IOException("Target encrypted file already exists for id $mediaId")
        }

        val tempMediaFile = File(mediaDir, "$mediaId$MEDIA_EXT$TEMP_SUFFIX")
        val tempThumbFile = File(thumbsDir, "$mediaId$THUMB_EXT$TEMP_SUFFIX")

        try {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IOException("Unable to open source media stream")

            val contentHash = input.use { stream ->
                cryptoManager.encryptStreamToFile(
                    inputStream = stream,
                    outputFile = tempMediaFile,
                    masterKey = masterKey,
                    totalSizeHint = expectedSizeBytes,
                    onProgress = { p -> onProgress(p * 0.85f) },
                    isCancelled = isCancelled
                )
            }

            if (isCancelled()) throw VaultCryptoException("Import cancelled")

            // Verify encrypted media file integrity (authenticates all chunks + EOF sentinel)
            val verifiedInfo = cryptoManager.verifyEncryptedFile(tempMediaFile, masterKey)
            onProgress(0.92f)

            // Generate and encrypt thumbnail strictly in memory (never written plaintext to disk)
            val thumbBytes = generateThumbnailBytes(sourceUri, isVideo)
            if (thumbBytes != null && thumbBytes.isNotEmpty()) {
                cryptoManager.encryptBytesToFile(thumbBytes, tempThumbFile, masterKey)
                cryptoManager.verifyEncryptedFile(tempThumbFile, masterKey)
            } else {
                // Create an authenticated empty thumbnail marker so file path remains consistent
                cryptoManager.encryptBytesToFile(ByteArray(0), tempThumbFile, masterKey)
            }

            // Atomic move temp -> final (only after both files pass verification)
            if (!tempMediaFile.renameTo(finalMediaFile)) {
                throw IOException("Failed to commit encrypted media file atomically")
            }
            if (!tempThumbFile.renameTo(finalThumbFile)) {
                finalMediaFile.delete()
                throw IOException("Failed to commit encrypted thumbnail atomically")
            }

            onProgress(1f)
            return EncryptedImportFiles(
                encryptedMediaFile = finalMediaFile,
                encryptedThumbnailFile = finalThumbFile,
                plaintextBytes = verifiedInfo.plaintextBytes,
                contentHash = contentHash
            )
        } catch (t: Throwable) {
            tempMediaFile.delete()
            tempThumbFile.delete()
            finalMediaFile.delete()
            finalThumbFile.delete()
            throw t
        }
    }

    override fun deleteEncryptedFiles(media: VaultMedia) {
        try {
            File(media.encryptedFilePath).delete()
        } catch (_: Exception) {
        }
        try {
            if (media.encryptedThumbnailPath.isNotBlank()) {
                File(media.encryptedThumbnailPath).delete()
            }
        } catch (_: Exception) {
        }
    }

    override fun cleanupOrphanedTempFiles() {
        mediaDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(TEMP_SUFFIX)) {
                file.delete()
            }
        }
        thumbsDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(TEMP_SUFFIX)) {
                file.delete()
            }
        }
    }

    override fun exportToPublicGallery(media: VaultMedia, masterKey: SecretKey): String {
        val encFile = File(media.encryptedFilePath)
        if (!encFile.exists()) {
            throw IOException("Encrypted source file is missing")
        }

        // Verify before exporting
        cryptoManager.verifyEncryptedFile(encFile, masterKey)

        val resolver = context.contentResolver
        val isVideo = media.mediaType == VaultMediaType.VIDEO
        val collection = if (isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, media.originalFileName)
            put(MediaStore.MediaColumns.MIME_TYPE, media.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relativeDir = if (isVideo) {
                    "${Environment.DIRECTORY_MOVIES}/Picnexa Restored"
                } else {
                    "${Environment.DIRECTORY_PICTURES}/Picnexa Restored"
                }
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val targetUri = resolver.insert(collection, values)
            ?: throw IOException("Failed to create MediaStore destination entry")

        try {
            val outStream = resolver.openOutputStream(targetUri)
                ?: throw IOException("Unable to open output stream for restored media")
            outStream.use { out ->
                cryptoManager.decryptFileToStream(encFile, out, masterKey)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(targetUri, doneValues, null, null)
            }
            return targetUri.toString()
        } catch (t: Throwable) {
            try {
                resolver.delete(targetUri, null, null)
            } catch (_: Exception) {
            }
            throw t
        }
    }

    private fun generateThumbnailBytes(uri: Uri, isVideo: Boolean): ByteArray? {
        val bitmap: Bitmap? = if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        } else {
            decodeSampledBitmap(uri, THUMB_MAX_DIM, THUMB_MAX_DIM)
        }

        if (bitmap == null) return null
        return try {
            val scaled = scaleBitmapDown(bitmap, THUMB_MAX_DIM)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            baos.toByteArray()
        } catch (_: Exception) {
            bitmap.recycle()
            null
        }
    }

    private fun decodeSampledBitmap(uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
            var inSampleSize = 1
            if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (ratio > 1f) {
            targetW = maxDim
            targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDim
            targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
