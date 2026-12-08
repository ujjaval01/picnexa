package com.uv.picnexa.data.vault.crypto

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class VaultCryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)

@Serializable
data class RecoveryMetadataPayload(
    val salt: String,
    val verifier: String,
    val wrappedMasterKey: String,
    val createdAt: Long
)

data class PinSlotMaterial(
    val saltBase64: String,
    val verifierBase64: String,
    val wrappedMasterKeyBase64: String
)

data class VerifiedFileInfo(
    val plaintextBytes: Long,
    val dataChunkCount: Long
)

interface KeystoreKeyProvider {
    fun getOrCreateBiometricKey(allowDeviceCredential: Boolean): SecretKey
    fun getBiometricKeyOrNull(): SecretKey?
    fun deleteBiometricKey()
}

class VaultCryptoManager(
    private val keystoreKeyProvider: KeystoreKeyProvider? = null
) {

    companion object {
        private const val AES_ALGORITHM = "AES"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_KEY_BITS = 512 // 256-bit KEK + 256-bit verifier material
        private const val MASTER_KEY_BYTES = 32 // 256-bit
        private const val SALT_BYTES = 16
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128

        private val FILE_MAGIC = byteArrayOf(0x50, 0x58, 0x56, 0x54) // "PXVT"
        private const val FORMAT_VERSION: Short = 1
        const val DEFAULT_CHUNK_SIZE = 256 * 1024 // 256 KB
        private const val FILE_ID_BYTES = 14
        private const val HEADER_SIZE = 4 + 2 + 4 + FILE_ID_BYTES // 24 bytes
        private const val RECORD_DATA: Byte = 0x01
        private const val RECORD_EOF: Byte = 0x02

        private const val AAD_PIN_SLOT = "picnexa-vault-pin-slot-v1"
        private const val AAD_RECOVERY_SLOT = "picnexa-vault-recovery-slot-v1"
        private const val AAD_BIOMETRIC_SLOT = "picnexa-vault-biometric-slot-v1"

        private val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray()
        private const val RECOVERY_CHAR_COUNT = 32 // 32 * 5 bits = 160 bits of entropy

        private val json = Json { ignoreUnknownKeys = true }
    }

    private val secureRandom = SecureRandom()

    fun generateMasterKey(): SecretKey {
        val raw = ByteArray(MASTER_KEY_BYTES)
        secureRandom.nextBytes(raw)
        return SecretKeySpec(raw, AES_ALGORITHM).also {
            Arrays.fill(raw, 0)
        }
    }

    fun generateRecoveryKey(): String {
        val chars = CharArray(RECOVERY_CHAR_COUNT)
        for (i in chars.indices) {
            chars[i] = RECOVERY_ALPHABET[secureRandom.nextInt(RECOVERY_ALPHABET.size)]
        }
        return buildString {
            for (i in chars.indices) {
                if (i > 0 && i % 4 == 0) append('-')
                append(chars[i])
            }
        }
    }

    fun normalizeRecoveryKey(input: String): String {
        return input.trim()
            .uppercase()
            .replace("-", "")
            .replace(" ", "")
    }

    fun createPinSlot(pin: String, masterKey: SecretKey): PinSlotMaterial {
        require(pin.length == 6 && pin.all { it.isDigit() }) { "PIN must be 6 digits" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = deriveKeys(pin.toCharArray(), salt)
        return try {
            val kek = SecretKeySpec(derived.kekBytes, AES_ALGORITHM)
            val wrapped = wrapKey(masterKey, kek, AAD_PIN_SLOT.toByteArray(Charsets.UTF_8))
            PinSlotMaterial(
                saltBase64 = encodeBase64(salt),
                verifierBase64 = encodeBase64(derived.verifierHash),
                wrappedMasterKeyBase64 = encodeBase64(wrapped)
            )
        } finally {
            derived.wipe()
        }
    }

    fun verifyPinAndUnwrapMasterKey(
        pin: String,
        saltBase64: String,
        verifierBase64: String,
        wrappedMasterKeyBase64: String
    ): SecretKey? {
        if (pin.length != 6 || !pin.all { it.isDigit() }) return null
        val salt = decodeBase64(saltBase64)
        val expectedVerifier = decodeBase64(verifierBase64)
        val wrapped = decodeBase64(wrappedMasterKeyBase64)
        val derived = deriveKeys(pin.toCharArray(), salt)
        return try {
            if (!MessageDigest.isEqual(derived.verifierHash, expectedVerifier)) {
                return null
            }
            val kek = SecretKeySpec(derived.kekBytes, AES_ALGORITHM)
            unwrapKey(wrapped, kek, AAD_PIN_SLOT.toByteArray(Charsets.UTF_8))
        } catch (e: GeneralSecurityException) {
            null
        } finally {
            derived.wipe()
        }
    }

    fun createRecoveryMetadata(recoveryKey: String, masterKey: SecretKey): String {
        val normalized = normalizeRecoveryKey(recoveryKey)
        require(normalized.length >= 16) { "Recovery key too short" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = deriveKeys(normalized.toCharArray(), salt)
        return try {
            val kek = SecretKeySpec(derived.kekBytes, AES_ALGORITHM)
            val wrapped = wrapKey(masterKey, kek, AAD_RECOVERY_SLOT.toByteArray(Charsets.UTF_8))
            val payload = RecoveryMetadataPayload(
                salt = encodeBase64(salt),
                verifier = encodeBase64(derived.verifierHash),
                wrappedMasterKey = encodeBase64(wrapped),
                createdAt = System.currentTimeMillis()
            )
            json.encodeToString(payload)
        } finally {
            derived.wipe()
        }
    }

    fun verifyRecoveryKeyAndUnwrapMasterKey(
        recoveryKey: String,
        recoveryMetadataJson: String
    ): SecretKey? {
        val normalized = normalizeRecoveryKey(recoveryKey)
        if (normalized.length < 16 || recoveryMetadataJson.isBlank()) return null
        val payload = try {
            json.decodeFromString<RecoveryMetadataPayload>(recoveryMetadataJson)
        } catch (_: Exception) {
            return null
        }
        val salt = decodeBase64(payload.salt)
        val expectedVerifier = decodeBase64(payload.verifier)
        val wrapped = decodeBase64(payload.wrappedMasterKey)
        val derived = deriveKeys(normalized.toCharArray(), salt)
        return try {
            if (!MessageDigest.isEqual(derived.verifierHash, expectedVerifier)) {
                return null
            }
            val kek = SecretKeySpec(derived.kekBytes, AES_ALGORITHM)
            unwrapKey(wrapped, kek, AAD_RECOVERY_SLOT.toByteArray(Charsets.UTF_8))
        } catch (_: GeneralSecurityException) {
            null
        } finally {
            derived.wipe()
        }
    }

    fun prepareBiometricEncryptCipher(allowDeviceCredential: Boolean): Cipher? {
        val provider = keystoreKeyProvider ?: return null
        return try {
            val key = provider.getOrCreateBiometricKey(allowDeviceCredential)
            Cipher.getInstance(AES_GCM_TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun prepareBiometricDecryptCipher(wrappedBase64: String): Cipher? {
        val provider = keystoreKeyProvider ?: return null
        return try {
            val key = provider.getBiometricKeyOrNull() ?: return null
            val blob = decodeBase64(wrappedBase64)
            if (blob.size <= GCM_IV_BYTES) return null
            val iv = blob.copyOfRange(0, GCM_IV_BYTES)
            Cipher.getInstance(AES_GCM_TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
        } catch (_: Exception) {
            null
        }
    }

    fun wrapMasterKeyWithAuthenticatedCipher(masterKey: SecretKey, cipher: Cipher): String {
        val iv = cipher.iv ?: throw VaultCryptoException("Authenticated cipher missing IV")
        val aad = AAD_BIOMETRIC_SLOT.toByteArray(Charsets.UTF_8)
        cipher.updateAAD(aad)
        val rawMaster = masterKey.encoded ?: throw VaultCryptoException("Master key not extractable")
        return try {
            val encrypted = cipher.doFinal(rawMaster)
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            encodeBase64(combined)
        } finally {
            Arrays.fill(rawMaster, 0)
        }
    }

    fun unwrapMasterKeyWithAuthenticatedCipher(
        wrappedBase64: String,
        cipher: Cipher
    ): SecretKey? {
        return try {
            val combined = decodeBase64(wrappedBase64)
            if (combined.size <= GCM_IV_BYTES) return null
            val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            cipher.updateAAD(AAD_BIOMETRIC_SLOT.toByteArray(Charsets.UTF_8))
            val rawMaster = cipher.doFinal(ciphertext)
            if (rawMaster.size != MASTER_KEY_BYTES) {
                Arrays.fill(rawMaster, 0)
                return null
            }
            SecretKeySpec(rawMaster, AES_ALGORITHM).also {
                Arrays.fill(rawMaster, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun deleteBiometricKey() {
        keystoreKeyProvider?.deleteBiometricKey()
    }

    /**
     * Encrypts [inputStream] into [outputFile] using chunked AES-256-GCM while computing the
     * SHA-256 hash of the plaintext in the same pass.
     * Returns SHA-256 hex string of the original plaintext.
     */
    fun encryptStreamToFile(
        inputStream: InputStream,
        outputFile: File,
        masterKey: SecretKey,
        totalSizeHint: Long = -1L,
        onProgress: ((Float) -> Unit)? = null,
        isCancelled: (() -> Boolean)? = null
    ): String {
        outputFile.parentFile?.mkdirs()
        val fileId = ByteArray(FILE_ID_BYTES).also { secureRandom.nextBytes(it) }
        val sha256 = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_CHUNK_SIZE)
        var totalPlainBytes = 0L
        var chunkIndex = 0L

        FileOutputStream(outputFile).use { fos ->
            val dos = DataOutputStream(fos)
            // Write fixed 24-byte header
            dos.write(FILE_MAGIC)
            dos.writeShort(FORMAT_VERSION.toInt())
            dos.writeInt(DEFAULT_CHUNK_SIZE)
            dos.write(fileId)

            while (true) {
                if (isCancelled?.invoke() == true) {
                    throw VaultCryptoException("Encryption cancelled")
                }
                val bytesRead = readFullyUpTo(inputStream, buffer)
                if (bytesRead <= 0) break

                sha256.update(buffer, 0, bytesRead)
                writeEncryptedChunk(
                    dos = dos,
                    fileId = fileId,
                    chunkIndex = chunkIndex,
                    recordType = RECORD_DATA,
                    plainBytes = buffer,
                    plainOffset = 0,
                    plainLen = bytesRead,
                    masterKey = masterKey
                )
                totalPlainBytes += bytesRead
                chunkIndex++
                if (totalSizeHint > 0) {
                    onProgress?.invoke((totalPlainBytes.toFloat() / totalSizeHint.toFloat()).coerceIn(0f, 0.98f))
                }
            }

            // Write authenticated EOF sentinel chunk binding exact size and chunk count
            val eofPayload = ByteBuffer.allocate(16)
                .putLong(totalPlainBytes)
                .putLong(chunkIndex)
                .array()
            writeEncryptedChunk(
                dos = dos,
                fileId = fileId,
                chunkIndex = chunkIndex,
                recordType = RECORD_EOF,
                plainBytes = eofPayload,
                plainOffset = 0,
                plainLen = eofPayload.size,
                masterKey = masterKey
            )
            dos.flush()
            fos.fd.sync()
            onProgress?.invoke(1f)
        }

        Arrays.fill(buffer, 0)
        return sha256.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Authenticates every chunk and the EOF sentinel of [encryptedFile] without retaining
     * plaintext in memory. Throws [VaultCryptoException] if corrupted, truncated, or wrong key.
     */
    fun verifyEncryptedFile(encryptedFile: File, masterKey: SecretKey): VerifiedFileInfo {
        if (!encryptedFile.exists() || !encryptedFile.isFile) {
            throw VaultCryptoException("Encrypted file does not exist")
        }
        return try {
            FileInputStream(encryptedFile).use { fis ->
                val dis = DataInputStream(fis)
                val header = readAndValidateHeader(dis)
                var chunkIndex = 0L
                var totalPlainBytes = 0L
                var sawEof = false

                while (true) {
                    val typeByte = fis.read()
                    if (typeByte == -1) {
                        break
                    }
                    val recordType = typeByte.toByte()
                    val iv = ByteArray(GCM_IV_BYTES)
                    dis.readFully(iv)
                    val cipherLen = dis.readInt()
                    if (cipherLen <= 16 || cipherLen > header.chunkSize + 64) {
                        throw VaultCryptoException("Invalid chunk length: $cipherLen")
                    }
                    val cipherBytes = ByteArray(cipherLen)
                    dis.readFully(cipherBytes)

                    val plain = decryptChunk(
                        fileId = header.fileId,
                        chunkIndex = chunkIndex,
                        recordType = recordType,
                        iv = iv,
                        cipherBytes = cipherBytes,
                        masterKey = masterKey
                    )
                    when (recordType) {
                        RECORD_DATA -> {
                            if (sawEof) {
                                throw VaultCryptoException("Unexpected data chunk after EOF sentinel")
                            }
                            totalPlainBytes += plain.size
                            Arrays.fill(plain, 0)
                            chunkIndex++
                        }
                        RECORD_EOF -> {
                            if (plain.size != 16) {
                                throw VaultCryptoException("Corrupted EOF sentinel length")
                            }
                            val bb = ByteBuffer.wrap(plain)
                            val expectedTotalBytes = bb.long
                            val expectedChunkCount = bb.long
                            if (expectedTotalBytes != totalPlainBytes || expectedChunkCount != chunkIndex) {
                                throw VaultCryptoException("File size/chunk count mismatch (possible truncation)")
                            }
                            sawEof = true
                        }
                        else -> throw VaultCryptoException("Unknown chunk record type: $recordType")
                    }
                }

                if (!sawEof) {
                    throw VaultCryptoException("Missing EOF sentinel (truncated file)")
                }
                VerifiedFileInfo(plaintextBytes = totalPlainBytes, dataChunkCount = chunkIndex)
            }
        } catch (e: VaultCryptoException) {
            throw e
        } catch (e: IOException) {
            throw VaultCryptoException("Encrypted file is truncated or unreadable", e)
        }
    }

    /**
     * Streams authenticated decrypted bytes from [encryptedFile] into [outputStream].
     * Throws [VaultCryptoException] on tampering, truncation, or wrong key.
     */
    fun decryptFileToStream(
        encryptedFile: File,
        outputStream: OutputStream,
        masterKey: SecretKey
    ): Long {
        if (!encryptedFile.exists() || !encryptedFile.isFile) {
            throw VaultCryptoException("Encrypted file missing")
        }
        return try {
            FileInputStream(encryptedFile).use { fis ->
                val dis = DataInputStream(fis)
                val header = readAndValidateHeader(dis)
                var chunkIndex = 0L
                var totalPlainBytes = 0L
                var sawEof = false

                while (true) {
                    val typeByte = fis.read()
                    if (typeByte == -1) break
                    val recordType = typeByte.toByte()
                    val iv = ByteArray(GCM_IV_BYTES)
                    dis.readFully(iv)
                    val cipherLen = dis.readInt()
                    if (cipherLen <= 16 || cipherLen > header.chunkSize + 64) {
                        throw VaultCryptoException("Invalid chunk length: $cipherLen")
                    }
                    val cipherBytes = ByteArray(cipherLen)
                    dis.readFully(cipherBytes)

                    val plain = decryptChunk(
                        fileId = header.fileId,
                        chunkIndex = chunkIndex,
                        recordType = recordType,
                        iv = iv,
                        cipherBytes = cipherBytes,
                        masterKey = masterKey
                    )
                    when (recordType) {
                        RECORD_DATA -> {
                            if (sawEof) throw VaultCryptoException("Unexpected chunk after EOF")
                            outputStream.write(plain)
                            totalPlainBytes += plain.size
                            Arrays.fill(plain, 0)
                            chunkIndex++
                        }
                        RECORD_EOF -> {
                            if (plain.size != 16) throw VaultCryptoException("Invalid EOF sentinel")
                            val bb = ByteBuffer.wrap(plain)
                            val expectedTotalBytes = bb.long
                            val expectedChunkCount = bb.long
                            if (expectedTotalBytes != totalPlainBytes || expectedChunkCount != chunkIndex) {
                                throw VaultCryptoException("Decrypted length mismatch")
                            }
                            sawEof = true
                        }
                        else -> throw VaultCryptoException("Unknown chunk type")
                    }
                }
                if (!sawEof) {
                    throw VaultCryptoException("Truncated encrypted file")
                }
                outputStream.flush()
                totalPlainBytes
            }
        } catch (e: VaultCryptoException) {
            throw e
        } catch (e: IOException) {
            throw VaultCryptoException("Encrypted file is truncated or corrupted", e)
        }
    }

    fun encryptBytesToFile(plainBytes: ByteArray, outputFile: File, masterKey: SecretKey) {
        ByteArrayInputStream(plainBytes).use { input ->
            encryptStreamToFile(input, outputFile, masterKey)
        }
    }

    fun decryptFileToBytes(encryptedFile: File, masterKey: SecretKey): ByteArray {
        val baos = ByteArrayOutputStream()
        decryptFileToStream(encryptedFile, baos, masterKey)
        return baos.toByteArray()
    }

    fun openRandomAccessReader(encryptedFile: File, masterKey: SecretKey): VaultChunkedFileReader {
        return VaultChunkedFileReader(encryptedFile, masterKey)
    }

    // ------------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------------

    private data class FileHeader(
        val version: Short,
        val chunkSize: Int,
        val fileId: ByteArray
    )

    private fun readAndValidateHeader(dis: DataInputStream): FileHeader {
        val magic = ByteArray(4)
        try {
            dis.readFully(magic)
        } catch (e: EOFException) {
            throw VaultCryptoException("File too short to contain header", e)
        }
        if (!magic.contentEquals(FILE_MAGIC)) {
            throw VaultCryptoException("Invalid encrypted file magic header")
        }
        val version = dis.readShort()
        if (version != FORMAT_VERSION) {
            throw VaultCryptoException("Unsupported encryption version: $version")
        }
        val chunkSize = dis.readInt()
        if (chunkSize <= 0 || chunkSize > 4 * 1024 * 1024) {
            throw VaultCryptoException("Invalid chunk size: $chunkSize")
        }
        val fileId = ByteArray(FILE_ID_BYTES)
        dis.readFully(fileId)
        return FileHeader(version, chunkSize, fileId)
    }

    private fun writeEncryptedChunk(
        dos: DataOutputStream,
        fileId: ByteArray,
        chunkIndex: Long,
        recordType: Byte,
        plainBytes: ByteArray,
        plainOffset: Int,
        plainLen: Int,
        masterKey: SecretKey
    ) {
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(buildChunkAad(fileId, chunkIndex, recordType))
        val cipherBytes = cipher.doFinal(plainBytes, plainOffset, plainLen)

        dos.writeByte(recordType.toInt())
        dos.write(iv)
        dos.writeInt(cipherBytes.size)
        dos.write(cipherBytes)
    }

    private fun decryptChunk(
        fileId: ByteArray,
        chunkIndex: Long,
        recordType: Byte,
        iv: ByteArray,
        cipherBytes: ByteArray,
        masterKey: SecretKey
    ): ByteArray {
        return try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(buildChunkAad(fileId, chunkIndex, recordType))
            cipher.doFinal(cipherBytes)
        } catch (e: GeneralSecurityException) {
            throw VaultCryptoException("Authentication failed at chunk $chunkIndex", e)
        }
    }

    private fun buildChunkAad(fileId: ByteArray, chunkIndex: Long, recordType: Byte): ByteArray {
        return ByteBuffer.allocate(FILE_ID_BYTES + 8 + 1)
            .put(fileId)
            .putLong(chunkIndex)
            .put(recordType)
            .array()
    }

    private fun wrapKey(targetKey: SecretKey, kek: SecretKey, aad: ByteArray): ByteArray {
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val raw = targetKey.encoded ?: throw VaultCryptoException("Key not extractable")
        return try {
            val encrypted = cipher.doFinal(raw)
            ByteArray(iv.size + encrypted.size).apply {
                System.arraycopy(iv, 0, this, 0, iv.size)
                System.arraycopy(encrypted, 0, this, iv.size, encrypted.size)
            }
        } finally {
            Arrays.fill(raw, 0)
        }
    }

    private fun unwrapKey(wrappedBlob: ByteArray, kek: SecretKey, aad: ByteArray): SecretKey {
        if (wrappedBlob.size <= GCM_IV_BYTES) {
            throw VaultCryptoException("Invalid wrapped key length")
        }
        val iv = wrappedBlob.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = wrappedBlob.copyOfRange(GCM_IV_BYTES, wrappedBlob.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val raw = cipher.doFinal(ciphertext)
        if (raw.size != MASTER_KEY_BYTES) {
            Arrays.fill(raw, 0)
            throw VaultCryptoException("Unexpected unwrapped master key size")
        }
        return SecretKeySpec(raw, AES_ALGORITHM).also {
            Arrays.fill(raw, 0)
        }
    }

    private data class DerivedKeys(
        val kekBytes: ByteArray,
        val verifierHash: ByteArray
    ) {
        fun wipe() {
            Arrays.fill(kekBytes, 0)
            Arrays.fill(verifierHash, 0)
        }
    }

    private fun deriveKeys(secretChars: CharArray, salt: ByteArray): DerivedKeys {
        val spec = PBEKeySpec(secretChars, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val fullKey = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return try {
            val kekBytes = fullKey.copyOfRange(0, 32)
            val verifierMaterial = fullKey.copyOfRange(32, 64)
            val verifierHash = MessageDigest.getInstance("SHA-256").digest(verifierMaterial)
            Arrays.fill(verifierMaterial, 0)
            DerivedKeys(kekBytes = kekBytes, verifierHash = verifierHash)
        } finally {
            Arrays.fill(fullKey, 0)
        }
    }

    private fun readFullyUpTo(input: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val read = input.read(buffer, total, buffer.size - total)
            if (read == -1) break
            total += read
        }
        return total
    }

    private fun encodeBase64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    private fun decodeBase64(str: String): ByteArray = Base64.getDecoder().decode(str)

    /**
     * Random-access authenticated chunk reader for zero-disk-cache video playback.
     */
    inner class VaultChunkedFileReader(
        encryptedFile: File,
        private val masterKey: SecretKey
    ) : Closeable {

        private val raf = RandomAccessFile(encryptedFile, "r")
        private val chunkSize: Int
        private val fileId: ByteArray
        private val dataChunkFileOffsets: LongArray
        private val dataChunkCipherLens: IntArray
        val totalPlaintextBytes: Long

        private var cachedChunkIndex: Int = -1
        private var cachedChunkPlain: ByteArray? = null

        init {
            try {
                val magic = ByteArray(4)
                raf.readFully(magic)
                if (!magic.contentEquals(FILE_MAGIC)) {
                    throw VaultCryptoException("Invalid magic header")
                }
                val version = raf.readShort()
                if (version != FORMAT_VERSION) {
                    throw VaultCryptoException("Unsupported format version: $version")
                }
                chunkSize = raf.readInt()
                if (chunkSize <= 0 || chunkSize > 4 * 1024 * 1024) {
                    throw VaultCryptoException("Invalid chunk size")
                }
                fileId = ByteArray(FILE_ID_BYTES)
                raf.readFully(fileId)

                val offsets = mutableListOf<Long>()
                val cipherLens = mutableListOf<Int>()
                var chunkIndex = 0L
                var eofTotalBytes: Long? = null
                val fileLength = raf.length()

                while (raf.filePointer < fileLength) {
                    val recordStart = raf.filePointer
                    val type = raf.readByte()
                    val iv = ByteArray(GCM_IV_BYTES)
                    raf.readFully(iv)
                    val cipherLen = raf.readInt()
                    if (cipherLen <= 16 || cipherLen > chunkSize + 64) {
                        throw VaultCryptoException("Invalid chunk cipher length")
                    }
                    if (type == RECORD_DATA) {
                        offsets.add(recordStart)
                        cipherLens.add(cipherLen)
                        raf.seek(raf.filePointer + cipherLen)
                        chunkIndex++
                    } else if (type == RECORD_EOF) {
                        val cipherBytes = ByteArray(cipherLen)
                        raf.readFully(cipherBytes)
                        val plain = decryptChunk(
                            fileId = fileId,
                            chunkIndex = chunkIndex,
                            recordType = RECORD_EOF,
                            iv = iv,
                            cipherBytes = cipherBytes,
                            masterKey = masterKey
                        )
                        if (plain.size != 16) throw VaultCryptoException("Invalid EOF record")
                        val bb = ByteBuffer.wrap(plain)
                        val expectedBytes = bb.long
                        val expectedChunks = bb.long
                        if (expectedChunks != chunkIndex) {
                            throw VaultCryptoException("Chunk count mismatch")
                        }
                        eofTotalBytes = expectedBytes
                        break
                    } else {
                        throw VaultCryptoException("Unknown chunk record type")
                    }
                }

                if (eofTotalBytes == null || raf.filePointer != fileLength) {
                    throw VaultCryptoException("Corrupted or truncated video file")
                }

                dataChunkFileOffsets = offsets.toLongArray()
                dataChunkCipherLens = cipherLens.toIntArray()
                totalPlaintextBytes = eofTotalBytes
            } catch (e: Exception) {
                try {
                    raf.close()
                } catch (_: IOException) {
                }
                if (e is VaultCryptoException) throw e
                throw VaultCryptoException("Failed to open encrypted file", e)
            }
        }

        fun readAt(position: Long, dest: ByteArray, destOffset: Int, length: Int): Int {
            if (length == 0) return 0
            if (position >= totalPlaintextBytes) return -1

            val chunkIdx = (position / chunkSize).toInt()
            if (chunkIdx !in dataChunkFileOffsets.indices) return -1

            val chunkPlain = loadAndCacheChunk(chunkIdx)
            val offsetInChunk = (position % chunkSize).toInt()
            val available = chunkPlain.size - offsetInChunk
            if (available <= 0) return -1

            val toCopy = minOf(length, available)
            System.arraycopy(chunkPlain, offsetInChunk, dest, destOffset, toCopy)
            return toCopy
        }

        private fun loadAndCacheChunk(chunkIdx: Int): ByteArray {
            if (cachedChunkIndex == chunkIdx && cachedChunkPlain != null) {
                return cachedChunkPlain!!
            }
            cachedChunkPlain?.let { Arrays.fill(it, 0) }
            cachedChunkPlain = null
            cachedChunkIndex = -1

            raf.seek(dataChunkFileOffsets[chunkIdx])
            val type = raf.readByte()
            val iv = ByteArray(GCM_IV_BYTES)
            raf.readFully(iv)
            val cipherLen = raf.readInt()
            val cipherBytes = ByteArray(cipherLen)
            raf.readFully(cipherBytes)

            val plain = decryptChunk(
                fileId = fileId,
                chunkIndex = chunkIdx.toLong(),
                recordType = type,
                iv = iv,
                cipherBytes = cipherBytes,
                masterKey = masterKey
            )
            cachedChunkIndex = chunkIdx
            cachedChunkPlain = plain
            return plain
        }

        override fun close() {
            cachedChunkPlain?.let { Arrays.fill(it, 0) }
            cachedChunkPlain = null
            cachedChunkIndex = -1
            raf.close()
        }
    }
}
