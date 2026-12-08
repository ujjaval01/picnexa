package com.uv.picnexa.vault

import com.uv.picnexa.data.vault.crypto.VaultCryptoException
import com.uv.picnexa.data.vault.crypto.VaultCryptoManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom

class VaultCryptoManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val crypto = VaultCryptoManager()

    @Test
    fun `encrypt and decrypt multi-chunk large payload preserves exact bytes and hides plaintext`() {
        val masterKey = crypto.generateMasterKey()
        // 640 KB > 2 x 256 KB chunks -> tests 3 chunks + EOF sentinel
        val plaintext = ByteArray(640 * 1024).also { SecureRandom().nextBytes(it) }
        // Embed recognizable JPEG header bytes to verify encrypted file does NOT look like JPEG
        plaintext[0] = 0xFF.toByte()
        plaintext[1] = 0xD8.toByte()
        plaintext[2] = 0xFF.toByte()
        plaintext[3] = 0xE0.toByte()

        val encFile = File(tempFolder.root, "large_media.pxv")
        val hash = crypto.encryptStreamToFile(ByteArrayInputStream(plaintext), encFile, masterKey)

        assertTrue(hash.isNotBlank())
        assertTrue(encFile.exists())

        // Verify file starts with PXVT magic header, not JPEG header
        val header = encFile.inputStream().use { it.readNBytes(4) }
        assertArrayEquals(byteArrayOf(0x50, 0x58, 0x56, 0x54), header)

        val verified = crypto.verifyEncryptedFile(encFile, masterKey)
        assertEquals(plaintext.size.toLong(), verified.plaintextBytes)
        assertEquals(3L, verified.dataChunkCount)

        val decryptedOut = ByteArrayOutputStream()
        val decryptedLen = crypto.decryptFileToStream(encFile, decryptedOut, masterKey)
        assertEquals(plaintext.size.toLong(), decryptedLen)
        assertArrayEquals(plaintext, decryptedOut.toByteArray())
    }

    @Test(expected = VaultCryptoException::class)
    fun `decrypting with wrong master key fails authentication`() {
        val key1 = crypto.generateMasterKey()
        val key2 = crypto.generateMasterKey()
        val encFile = File(tempFolder.root, "secret.pxv")
        crypto.encryptBytesToFile("Sensitive image bytes".toByteArray(), encFile, key1)

        crypto.decryptFileToBytes(encFile, key2)
    }

    @Test(expected = VaultCryptoException::class)
    fun `corrupted ciphertext bit flip fails GCM verification`() {
        val key = crypto.generateMasterKey()
        val encFile = File(tempFolder.root, "corrupt.pxv")
        crypto.encryptBytesToFile(ByteArray(1024) { it.toByte() }, encFile, key)

        // Flip a byte inside the encrypted payload
        RandomAccessFile(encFile, "rw").use { raf ->
            val targetPos = 50L
            raf.seek(targetPos)
            val original = raf.readByte().toInt()
            raf.seek(targetPos)
            raf.writeByte(original xor 0xFF)
        }

        crypto.verifyEncryptedFile(encFile, key)
    }

    @Test(expected = VaultCryptoException::class)
    fun `truncated encrypted file without EOF sentinel fails verification`() {
        val key = crypto.generateMasterKey()
        val encFile = File(tempFolder.root, "truncated.pxv")
        crypto.encryptBytesToFile(ByteArray(300 * 1024) { 0x42 }, encFile, key)

        // Truncate last 32 bytes (removes EOF sentinel / tag)
        RandomAccessFile(encFile, "rw").use { raf ->
            raf.setLength(raf.length() - 32)
        }

        crypto.verifyEncryptedFile(encFile, key)
    }

    @Test
    fun `random access chunked reader seeks and reads across chunk boundaries`() {
        val key = crypto.generateMasterKey()
        val totalSize = 300 * 1024
        val plaintext = ByteArray(totalSize) { (it % 251).toByte() }
        val encFile = File(tempFolder.root, "video.pxv")
        crypto.encryptBytesToFile(plaintext, encFile, key)

        crypto.openRandomAccessReader(encFile, key).use { reader ->
            assertEquals(totalSize.toLong(), reader.totalPlaintextBytes)

            // Read straddling the 256 KB boundary
            val boundaryStart = VaultCryptoManager.DEFAULT_CHUNK_SIZE - 100
            val out = ByteArray(200)
            var offset = 0
            while (offset < out.size) {
                val read = reader.readAt(boundaryStart.toLong() + offset, out, offset, out.size - offset)
                assertTrue(read > 0)
                offset += read
            }
            assertArrayEquals(plaintext.copyOfRange(boundaryStart, boundaryStart + 200), out)
        }
    }

    @Test(expected = VaultCryptoException::class)
    fun `cancelled encryption aborts cleanly`() {
        val key = crypto.generateMasterKey()
        val encFile = File(tempFolder.root, "cancelled.pxv")
        var calls = 0
        crypto.encryptStreamToFile(
            inputStream = ByteArrayInputStream(ByteArray(600 * 1024)),
            outputFile = encFile,
            masterKey = key,
            isCancelled = {
                calls++
                calls > 1
            }
        )
    }

    @Test
    fun `pin key wrapping uses salt and verifies pin without storing plaintext pin`() {
        val masterKey = crypto.generateMasterKey()
        val pin = "482910"
        val slot1 = crypto.createPinSlot(pin, masterKey)
        val slot2 = crypto.createPinSlot(pin, masterKey)

        // Random salts produce distinct verifiers & wrapped blobs
        assertNotEquals(slot1.saltBase64, slot2.saltBase64)
        assertNotEquals(slot1.wrappedMasterKeyBase64, slot2.wrappedMasterKeyBase64)
        assertFalse(slot1.verifierBase64.contains(pin))
        assertFalse(slot1.wrappedMasterKeyBase64.contains(pin))

        val unwrapped = crypto.verifyPinAndUnwrapMasterKey(
            pin = pin,
            saltBase64 = slot1.saltBase64,
            verifierBase64 = slot1.verifierBase64,
            wrappedMasterKeyBase64 = slot1.wrappedMasterKeyBase64
        )
        assertNotNull(unwrapped)
        assertArrayEquals(masterKey.encoded, unwrapped!!.encoded)

        val wrongPinResult = crypto.verifyPinAndUnwrapMasterKey(
            pin = "000000",
            saltBase64 = slot1.saltBase64,
            verifierBase64 = slot1.verifierBase64,
            wrappedMasterKeyBase64 = slot1.wrappedMasterKeyBase64
        )
        assertNull(wrongPinResult)
    }

    @Test
    fun `recovery key wraps and unwraps master key offline`() {
        val masterKey = crypto.generateMasterKey()
        val recoveryKey = crypto.generateRecoveryKey()
        val metadata = crypto.createRecoveryMetadata(recoveryKey, masterKey)

        // Case-insensitive and hyphen-tolerant recovery input
        val formattedInput = recoveryKey.lowercase().replace("-", " ")
        val unwrapped = crypto.verifyRecoveryKeyAndUnwrapMasterKey(formattedInput, metadata)
        assertNotNull(unwrapped)
        assertArrayEquals(masterKey.encoded, unwrapped!!.encoded)

        val wrongRecovery = crypto.verifyRecoveryKeyAndUnwrapMasterKey("AAAA-BBBB-CCCC-DDDD-EEEE-FFFF-GGGG-HHHH", metadata)
        assertNull(wrongRecovery)
    }
}
