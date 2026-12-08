package com.uv.picnexa.vault

import com.uv.picnexa.data.vault.crypto.VaultCryptoException
import com.uv.picnexa.data.vault.crypto.VaultCryptoManager
import com.uv.picnexa.data.vault.crypto.VaultSessionManager
import com.uv.picnexa.data.vault.repository.VaultRepositoryImpl
import com.uv.picnexa.data.vault.storage.InsufficientStorageException
import com.uv.picnexa.data.vault.storage.SourceMediaMetadata
import com.uv.picnexa.data.vault.storage.VaultStorageBackend
import com.uv.picnexa.data.vault.storage.VaultStorageManager
import com.uv.picnexa.domain.vault.model.AutoLockDuration
import com.uv.picnexa.domain.vault.model.CustomFolderDeleteStrategy
import com.uv.picnexa.domain.vault.model.VaultAuthResult
import com.uv.picnexa.domain.vault.model.VaultFolderType
import com.uv.picnexa.domain.vault.model.VaultImportCandidate
import com.uv.picnexa.domain.vault.model.VaultMedia
import com.uv.picnexa.domain.vault.model.VaultMediaType
import com.uv.picnexa.domain.vault.repository.VaultRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import javax.crypto.SecretKey

class VaultRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var dao: FakeVaultDao
    private lateinit var crypto: VaultCryptoManager
    private lateinit var fakeStorage: TestVaultStorageBackend
    private lateinit var repository: VaultRepositoryImpl
    private var fakeTimeMillis = 1_700_000_000_000L

    @Before
    fun setup() {
        dao = FakeVaultDao()
        crypto = VaultCryptoManager()
        fakeStorage = TestVaultStorageBackend(tempFolder.root, crypto)
        repository = VaultRepositoryImpl(
            vaultDao = dao,
            cryptoManager = crypto,
            storageBackend = fakeStorage,
            clock = { fakeTimeMillis }
        )
    }

    @Test
    fun `initial setup creates Photos and Videos default folders exactly once and persists across restarts`() = runBlocking {
        val setup = repository.initializeVault(
            pin = "123456",
            enableBiometric = false,
            biometricCipher = null,
            enableDeviceCredentialFallback = false
        )
        assertNotNull(setup.masterKey)
        assertTrue(setup.recoveryKey.isNotBlank())

        val folders = repository.observeFolders().first()
        assertEquals(2, folders.size)
        assertEquals("Photos", folders[0].name)
        assertEquals(VaultFolderType.DEFAULT_PHOTOS, folders[0].folderType)
        assertEquals("Videos", folders[1].name)
        assertEquals(VaultFolderType.DEFAULT_VIDEOS, folders[1].folderType)

        // Second setup attempt must fail and must NOT duplicate default folders
        var secondSetupFailed = false
        try {
            repository.initializeVault("654321", false, null, false)
        } catch (_: IllegalStateException) {
            secondSetupFailed = true
        }
        assertTrue(secondSetupFailed)
        assertEquals(2, repository.observeFolders().first().size)

        // Create custom folder
        val custom = repository.createCustomFolder("Passports").getOrThrow()

        // Simulate app restart with new repository instance backed by same persisted DAO & storage
        val restartedRepo = VaultRepositoryImpl(dao, crypto, fakeStorage, clock = { fakeTimeMillis })
        val persistedFolders = restartedRepo.observeFolders().first()
        assertEquals(3, persistedFolders.size)
        assertEquals(listOf("Photos", "Videos", "Passports"), persistedFolders.map { it.name })
        assertEquals(custom.id, persistedFolders[2].id)
    }

    @Test
    fun `default folders cannot be renamed or deleted`() = runBlocking {
        repository.initializeVault("123456", false, null, false)

        val renamePhotos = repository.renameCustomFolder(VaultRepository.DEFAULT_PHOTOS_FOLDER_ID, "My Pics")
        assertTrue(renamePhotos.isFailure)

        val deleteVideos = repository.deleteCustomFolder(
            VaultRepository.DEFAULT_VIDEOS_FOLDER_ID,
            CustomFolderDeleteStrategy.DELETE_ALL_MEDIA
        )
        assertTrue(deleteVideos.isFailure)
        assertEquals(2, repository.observeFolders().first().size)
    }

    @Test
    fun `import routes photos and videos to defaults, skips duplicates, and decrypts accurately`() = runBlocking {
        val setup = repository.initializeVault("123456", false, null, false)
        val photoBytes = "fake-jpeg-data-1".toByteArray()
        val videoBytes = "fake-mp4-video-data-1".toByteArray()

        fakeStorage.registerSource("content://gallery/1", photoBytes)
        fakeStorage.registerSource("content://gallery/2", videoBytes)
        fakeStorage.registerSource("content://gallery/1_copy", photoBytes)

        val summary = repository.importMedia(
            candidates = listOf(
                VaultImportCandidate("content://gallery/1", "vacation.jpg", "image/jpeg", isVideo = false),
                VaultImportCandidate("content://gallery/2", "clip.mp4", "video/mp4", isVideo = true),
                // Duplicate photo content under different URI
                VaultImportCandidate("content://gallery/1_copy", "vacation_copy.jpg", "image/jpeg", isVideo = false)
            ),
            destinationFolderId = null,
            masterKey = setup.masterKey,
            onProgress = {},
            isCancelled = { false }
        )

        assertEquals(2, summary.importedItems.size)
        assertEquals(1, summary.skippedDuplicateCount)
        assertEquals(0, summary.failedCount)

        fakeStorage.registerSource("content://gallery/dup", photoBytes)
        val dupSummary = repository.importMedia(
            candidates = listOf(
                VaultImportCandidate("content://gallery/dup", "vacation_dup.jpg", "image/jpeg", isVideo = false)
            ),
            destinationFolderId = null,
            masterKey = setup.masterKey,
            onProgress = {},
            isCancelled = { false }
        )
        assertEquals(0, dupSummary.importedItems.size)
        assertEquals(1, dupSummary.skippedDuplicateCount)
        assertEquals(0, dupSummary.failedCount)

        val photosInDefault = repository.observeMediaInFolder(VaultRepository.DEFAULT_PHOTOS_FOLDER_ID).first()
        val videosInDefault = repository.observeMediaInFolder(VaultRepository.DEFAULT_VIDEOS_FOLDER_ID).first()
        assertEquals(1, photosInDefault.size)
        assertEquals(1, videosInDefault.size)

        // Verify raw encrypted file on disk is NOT readable as plaintext photo
        val encFile = File(photosInDefault.first().encryptedFilePath)
        assertFalse(encFile.readBytes().contentEquals(photoBytes))

        // Verify decryption restores exact bytes
        val decrypted = repository.decryptPhotoBytes(photosInDefault.first(), setup.masterKey)
        assertArrayEquals(photoBytes, decrypted)
    }

    @Test
    fun `interrupted import cleans temp files and insufficient storage preserves committed items`() = runBlocking {
        val setup = repository.initializeVault("123456", false, null, false)
        fakeStorage.registerSource("content://gallery/ok", "first-photo".toByteArray())
        fakeStorage.registerSource("content://gallery/big", "second-photo".toByteArray())

        // Simulate cancellation before second item
        var cancel = false
        val cancelSummary = repository.importMedia(
            candidates = listOf(
                VaultImportCandidate("content://gallery/ok", "ok.jpg", "image/jpeg", isVideo = false),
                VaultImportCandidate("content://gallery/big", "second.jpg", "image/jpeg", isVideo = false)
            ),
            destinationFolderId = null,
            masterKey = setup.masterKey,
            onProgress = { progress ->
                if (progress.currentIndex == 1 && progress.currentFileProgress >= 1f) {
                    cancel = true
                }
            },
            isCancelled = { cancel }
        )
        assertEquals(1, cancelSummary.importedItems.size)
        assertEquals(0, fakeStorage.countTempFiles())

        // Simulate insufficient storage on next import
        fakeStorage.simulateLowStorage = true
        fakeStorage.registerSource("content://gallery/fail", "wont-fit".toByteArray())
        val lowSpaceSummary = repository.importMedia(
            candidates = listOf(
                VaultImportCandidate("content://gallery/fail", "fail.jpg", "image/jpeg", isVideo = false)
            ),
            destinationFolderId = null,
            masterKey = setup.masterKey,
            onProgress = {},
            isCancelled = { false }
        )
        assertEquals(0, lowSpaceSummary.importedItems.size)
        assertEquals(1, lowSpaceSummary.failedCount)
        assertTrue(lowSpaceSummary.errorMessage?.contains("Insufficient") == true)
        assertEquals(0, fakeStorage.countTempFiles())
        // First committed item remains intact
        assertEquals(1, repository.observeMediaInFolder(VaultRepository.DEFAULT_PHOTOS_FOLDER_ID).first().size)
    }

    @Test
    fun `deleting custom folder moves or deletes encrypted contents as chosen`() = runBlocking {
        val setup = repository.initializeVault("123456", false, null, false)
        val folderA = repository.createCustomFolder("Secret Docs").getOrThrow()
        val folderB = repository.createCustomFolder("Archive").getOrThrow()

        fakeStorage.registerSource("content://g/1", "doc-photo".toByteArray())
        fakeStorage.registerSource("content://g/2", "doc-video".toByteArray())

        repository.importMedia(
            candidates = listOf(
                VaultImportCandidate("content://g/1", "id.jpg", "image/jpeg", isVideo = false),
                VaultImportCandidate("content://g/2", "note.mp4", "video/mp4", isVideo = true)
            ),
            destinationFolderId = folderA.id,
            masterKey = setup.masterKey,
            onProgress = {},
            isCancelled = { false }
        )

        // Delete folderA while moving contents to default Photos/Videos
        repository.deleteCustomFolder(folderA.id, CustomFolderDeleteStrategy.MOVE_TO_DEFAULTS).getOrThrow()
        assertEquals(1, repository.observeMediaInFolder(VaultRepository.DEFAULT_PHOTOS_FOLDER_ID).first().size)
        assertEquals(1, repository.observeMediaInFolder(VaultRepository.DEFAULT_VIDEOS_FOLDER_ID).first().size)

        // Import to folderB then delete folderB + media permanently
        fakeStorage.registerSource("content://g/3", "archive-photo".toByteArray())
        val imp = repository.importMedia(
            candidates = listOf(VaultImportCandidate("content://g/3", "a.jpg", "image/jpeg", isVideo = false)),
            destinationFolderId = folderB.id,
            masterKey = setup.masterKey,
            onProgress = {},
            isCancelled = { false }
        )
        val encPath = imp.importedItems.first().encryptedFilePath
        assertTrue(File(encPath).exists())

        repository.deleteCustomFolder(folderB.id, CustomFolderDeleteStrategy.DELETE_ALL_MEDIA).getOrThrow()
        assertFalse(File(encPath).exists())
        assertEquals(2, repository.observeFolders().first().size)
    }

    @Test
    fun `pin lockout, pin change, recovery flow, and integrity verification work offline`() = runBlocking {
        val setup = repository.initializeVault("111111", false, null, false)
        fakeStorage.registerSource("content://g/1", "precious".toByteArray())
        val imp = repository.importMedia(
            candidates = listOf(VaultImportCandidate("content://g/1", "p.jpg", "image/jpeg", isVideo = false)),
            destinationFolderId = null,
            masterKey = setup.masterKey,
            onProgress = {},
            isCancelled = { false }
        )
        val media = imp.importedItems.first()

        // 5 wrong attempts trigger lockout
        repeat(5) {
            val res = repository.verifyAndUnlockWithPin("999999")
            assertTrue(res is VaultAuthResult.InvalidPin)
        }
        val lockedOut = repository.verifyAndUnlockWithPin("111111")
        assertTrue(lockedOut is VaultAuthResult.LockedOut)

        // Advance clock past 30s lockout
        fakeTimeMillis += 35_000L
        val unlocked = repository.verifyAndUnlockWithPin("111111")
        assertTrue(unlocked is VaultAuthResult.Success)

        // Change PIN and verify old files still decrypt with new PIN
        val changeResult = repository.changePin("111111", "222222")
        assertTrue(changeResult is VaultAuthResult.Success)
        assertTrue(repository.verifyAndUnlockWithPin("111111") is VaultAuthResult.InvalidPin)
        val newPinUnlock = repository.verifyAndUnlockWithPin("222222") as VaultAuthResult.Success
        assertArrayEquals("precious".toByteArray(), repository.decryptPhotoBytes(media, newPinUnlock.masterKey))

        // Recover with recovery key -> resets PIN to 333333 -> still decrypts same file
        val recovered = repository.recoverWithKeyAndResetPin(setup.recoveryKey, "333333") as VaultAuthResult.Success
        assertArrayEquals("precious".toByteArray(), repository.decryptPhotoBytes(media, recovered.masterKey))

        // Integrity check passes when intact, flags corrupted when file tampered
        val okReport = repository.verifyVaultIntegrity(recovered.masterKey)
        assertEquals(1, okReport.validCount)
        assertTrue(okReport.corruptedIds.isEmpty())

        File(media.encryptedFilePath).appendBytes(byteArrayOf(0x01, 0x02))
        val badReport = repository.verifyVaultIntegrity(recovered.masterKey)
        assertEquals(0, badReport.validCount)
        assertEquals(listOf(media.id), badReport.corruptedIds)
    }

    @Test
    fun `session manager enforces immediate and timed auto-lock transitions`() {
        val session = VaultSessionManager()
        val key = crypto.generateMasterKey()

        // Immediate lock on background
        session.unlock(key, AutoLockDuration.IMMEDIATE)
        assertTrue(session.isUnlocked.value)
        session.onAppBackgrounded(nowMillis = 1_000L)
        assertFalse(session.isUnlocked.value)
        assertNull(session.getMasterKeyOrNull())

        // 30 seconds grace period
        session.unlock(key, AutoLockDuration.THIRTY_SECONDS)
        session.onAppBackgrounded(nowMillis = 10_000L)
        session.onAppForegrounded(nowMillis = 25_000L) // 15s < 30s -> stays unlocked
        assertTrue(session.isUnlocked.value)

        session.onAppBackgrounded(nowMillis = 30_000L)
        session.onAppForegrounded(nowMillis = 61_000L) // 31s >= 30s -> locked!
        assertFalse(session.isUnlocked.value)

        // Screen off always locks immediately
        session.unlock(key, AutoLockDuration.FIVE_MINUTES)
        session.onScreenOff()
        assertFalse(session.isUnlocked.value)

        // System prompt suppression prevents false background lock
        session.unlock(key, AutoLockDuration.IMMEDIATE)
        session.setSuppressNextBackgroundLock(true)
        session.onAppBackgrounded(nowMillis = 100_000L)
        assertTrue(session.isUnlocked.value)
        session.onAppForegrounded(nowMillis = 105_000L)
        assertTrue(session.isUnlocked.value)
    }

    private class TestVaultStorageBackend(
        private val root: File,
        private val crypto: VaultCryptoManager
    ) : VaultStorageBackend {

        private val sources = mutableMapOf<String, ByteArray>()
        var simulateLowStorage = false

        private val mediaDir = File(root, "vault/media").apply { mkdirs() }
        private val thumbsDir = File(root, "vault/thumbs").apply { mkdirs() }

        fun registerSource(uri: String, bytes: ByteArray) {
            sources[uri] = bytes
        }

        fun countTempFiles(): Int {
            val m = mediaDir.listFiles()?.count { it.name.endsWith(".tmp") } ?: 0
            val t = thumbsDir.listFiles()?.count { it.name.endsWith(".tmp") } ?: 0
            return m + t
        }

        override fun getMediaFile(mediaId: String): File = File(mediaDir, "$mediaId.pxv")
        override fun getThumbnailFile(mediaId: String): File = File(thumbsDir, "$mediaId.pxt")
        override fun resolveExistingMediaFile(encryptedFilePath: String): File = File(encryptedFilePath)

        override fun readSourceMetadata(
            uriString: String,
            fallbackName: String,
            fallbackMime: String,
            isVideo: Boolean
        ): SourceMediaMetadata {
            val bytes = sources[uriString] ?: ByteArray(0)
            return SourceMediaMetadata(
                displayName = fallbackName,
                mimeType = fallbackMime,
                sizeBytes = bytes.size.toLong(),
                durationMs = if (isVideo) 5000L else 0L,
                width = 100,
                height = 100
            )
        }

        override fun encryptAndVerifyFromUri(
            mediaId: String,
            sourceUriString: String,
            isVideo: Boolean,
            expectedSizeBytes: Long,
            masterKey: SecretKey,
            onProgress: (Float) -> Unit,
            isCancelled: () -> Boolean
        ): VaultStorageManager.EncryptedImportFiles {
            if (simulateLowStorage) {
                throw InsufficientStorageException("Insufficient storage space")
            }
            val srcBytes = sources[sourceUriString] ?: throw IllegalArgumentException("Missing source $sourceUriString")
            val tempMedia = File(mediaDir, "$mediaId.pxv.tmp")
            val finalMedia = getMediaFile(mediaId)
            val tempThumb = File(thumbsDir, "$mediaId.pxt.tmp")
            val finalThumb = getThumbnailFile(mediaId)

            return try {
                val hash = crypto.encryptStreamToFile(
                    inputStream = ByteArrayInputStream(srcBytes),
                    outputFile = tempMedia,
                    masterKey = masterKey,
                    totalSizeHint = srcBytes.size.toLong(),
                    onProgress = onProgress,
                    isCancelled = isCancelled
                )
                val verified = crypto.verifyEncryptedFile(tempMedia, masterKey)
                crypto.encryptBytesToFile(byteArrayOf(1, 2, 3), tempThumb, masterKey)
                crypto.verifyEncryptedFile(tempThumb, masterKey)
                if (!tempMedia.renameTo(finalMedia) || !tempThumb.renameTo(finalThumb)) {
                    throw VaultCryptoException("Atomic rename failed")
                }
                VaultStorageManager.EncryptedImportFiles(
                    encryptedMediaFile = finalMedia,
                    encryptedThumbnailFile = finalThumb,
                    plaintextBytes = verified.plaintextBytes,
                    contentHash = hash
                )
            } catch (t: Throwable) {
                tempMedia.delete()
                tempThumb.delete()
                finalMedia.delete()
                finalThumb.delete()
                throw t
            }
        }

        override fun deleteEncryptedFiles(media: VaultMedia) {
            File(media.encryptedFilePath).delete()
            File(media.encryptedThumbnailPath).delete()
        }

        override fun cleanupOrphanedTempFiles() {
            mediaDir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { it.delete() }
            thumbsDir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { it.delete() }
        }

        override fun exportToPublicGallery(media: VaultMedia, masterKey: SecretKey): String {
            val out = File(root, "exported_${media.originalFileName}")
            out.outputStream().use { fos ->
                crypto.decryptFileToStream(File(media.encryptedFilePath), fos, masterKey)
            }
            return out.toURI().toString()
        }
    }
}
