package com.uv.picnexa.data.vault.crypto

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import java.io.File
import java.io.IOException
import javax.crypto.SecretKey

/**
 * Media3 DataSource that decrypts chunked AES-256-GCM vault video files on-the-fly in memory.
 * Zero plaintext video bytes are ever written to disk or public cache.
 */
@OptIn(UnstableApi::class)
class VaultEncryptedDataSource(
    private val fileProvider: (Uri) -> File?,
    private val masterKeyProvider: () -> SecretKey?
) : BaseDataSource(/* isNetwork = */ false) {

    private var reader: VaultCryptoManager.VaultChunkedFileReader? = null
    private var currentUri: Uri? = null
    private var readPosition: Long = 0L
    private var bytesRemaining: Long = 0L
    private var opened: Boolean = false
    private val cryptoManager = VaultCryptoManager()

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val uri = dataSpec.uri
        currentUri = uri

        val file = fileProvider(uri)
            ?: throw IOException("Encrypted vault media file not found for $uri")
        val masterKey = masterKeyProvider()
            ?: throw IOException("Vault is locked; master key unavailable")

        val chunkedReader = try {
            cryptoManager.openRandomAccessReader(file, masterKey)
        } catch (e: VaultCryptoException) {
            throw IOException("Failed to authenticate encrypted video: ${e.message}", e)
        }
        reader = chunkedReader

        val totalLength = chunkedReader.totalPlaintextBytes
        if (dataSpec.position > totalLength) {
            chunkedReader.close()
            reader = null
            throw IOException("Requested position ${dataSpec.position} beyond EOF $totalLength")
        }

        readPosition = dataSpec.position
        bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            minOf(dataSpec.length, totalLength - readPosition)
        } else {
            totalLength - readPosition
        }

        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        val activeReader = reader ?: throw IOException("DataSource not opened")
        val toRead = minOf(length.toLong(), bytesRemaining).toInt()
        val readCount = try {
            activeReader.readAt(readPosition, buffer, offset, toRead)
        } catch (e: VaultCryptoException) {
            throw IOException("Decryption authentication failed during playback", e)
        }

        if (readCount <= 0) {
            return C.RESULT_END_OF_INPUT
        }

        readPosition += readCount
        bytesRemaining -= readCount
        bytesTransferred(readCount)
        return readCount
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        currentUri = null
        try {
            reader?.close()
        } finally {
            reader = null
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }

    class Factory(
        private val fileProvider: (Uri) -> File?,
        private val masterKeyProvider: () -> SecretKey?
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return VaultEncryptedDataSource(fileProvider, masterKeyProvider)
        }
    }
}
