package com.uv.picnexa.features.vault

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uv.picnexa.data.vault.crypto.VaultCryptoManager
import com.uv.picnexa.data.vault.crypto.VaultEncryptedDataSource
import com.uv.picnexa.data.vault.crypto.VaultSessionManager
import com.uv.picnexa.data.vault.storage.VaultStorageBackend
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
import com.uv.picnexa.domain.vault.model.VaultStats
import com.uv.picnexa.domain.vault.repository.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.crypto.Cipher
import javax.inject.Inject

enum class VaultSubScreen {
    HOME,
    FOLDER_DETAIL,
    IMPORT,
    VIEWER,
    SETTINGS,
    SECURITY_ACCESS,
    AUTO_LOCK
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class VaultViewModel @Inject constructor(
    private val vaultRepository: VaultRepository,
    private val sessionManager: VaultSessionManager,
    private val cryptoManager: VaultCryptoManager,
    private val storageBackend: VaultStorageBackend
) : ViewModel() {

    val settings: StateFlow<VaultSettings> = vaultRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, VaultSettings())

    val isUnlocked: StateFlow<Boolean> = sessionManager.isUnlocked

    val folders: StateFlow<List<VaultFolder>> = vaultRepository.observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<VaultStats> = vaultRepository.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VaultStats())

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _currentSubScreen = MutableStateFlow(VaultSubScreen.HOME)
    val currentSubScreen: StateFlow<VaultSubScreen> = _currentSubScreen.asStateFlow()

    private val _activeFolderId = MutableStateFlow<String?>(null)
    val activeFolderId: StateFlow<String?> = _activeFolderId.asStateFlow()

    private val _viewerMediaId = MutableStateFlow<String?>(null)
    val viewerMediaId: StateFlow<String?> = _viewerMediaId.asStateFlow()

    private val _showRecoveryFlow = MutableStateFlow(false)
    val showRecoveryFlow: StateFlow<Boolean> = _showRecoveryFlow.asStateFlow()

    val activeFolderMedia: StateFlow<List<VaultMedia>> = _activeFolderId
        .flatMapLatest { folderId ->
            if (folderId == null) flowOf(emptyList())
            else vaultRepository.observeMediaInFolder(folderId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Auth & Lockout UI State
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _lockoutRemainingSeconds = MutableStateFlow(0L)
    val lockoutRemainingSeconds: StateFlow<Long> = _lockoutRemainingSeconds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Import UI State
    private val _importProgress = MutableStateFlow<VaultImportProgress?>(null)
    val importProgress: StateFlow<VaultImportProgress?> = _importProgress.asStateFlow()

    private val _importSummary = MutableStateFlow<VaultImportSummary?>(null)
    val importSummary: StateFlow<VaultImportSummary?> = _importSummary.asStateFlow()

    private val _pendingOriginalDeleteUris = MutableStateFlow<List<String>>(emptyList())
    val pendingOriginalDeleteUris: StateFlow<List<String>> = _pendingOriginalDeleteUris.asStateFlow()

    private val _importDestinationFolderId = MutableStateFlow<String?>(null)
    val importDestinationFolderId: StateFlow<String?> = _importDestinationFolderId.asStateFlow()

    @Volatile
    private var cancelImportRequested = false

    // Integrity Report
    private val _integrityReport = MutableStateFlow<VaultIntegrityReport?>(null)
    val integrityReport: StateFlow<VaultIntegrityReport?> = _integrityReport.asStateFlow()

    // Regenerated recovery key dialog
    private val _newRecoveryKey = MutableStateFlow<String?>(null)
    val newRecoveryKey: StateFlow<String?> = _newRecoveryKey.asStateFlow()

    // Strictly volatile RAM cache for decrypted thumbnails & photos (wiped on lock/clear)
    private val thumbnailBitmapCache = object : LruCache<String, Bitmap>(64) {}
    private val fullPhotoCache = object : LruCache<String, ByteArray>(8) {}

    // Media3 DataSource.Factory for zero-disk-leak encrypted video playback
    val videoDataSourceFactory = VaultEncryptedDataSource.Factory(
        fileProvider = { uri ->
            val mediaId = uri.lastPathSegment ?: return@Factory null
            val file = storageBackend.getMediaFile(mediaId)
            if (file.exists()) file else null
        },
        masterKeyProvider = { sessionManager.getMasterKeyOrNull() }
    )

    init {
        viewModelScope.launch {
            val loaded = vaultRepository.getSettings()
            sessionManager.updateAutoLockDuration(loaded.autoLockDuration)
            _settingsLoaded.value = true
            startLockoutTickerIfNeeded(loaded.lockoutUntilMillis)
        }

        // Wipe in-memory decrypted caches whenever vault locks
        viewModelScope.launch {
            sessionManager.isUnlocked.collect { unlocked ->
                if (!unlocked) {
                    clearDecryptedMemoryCaches()
                    _currentSubScreen.value = VaultSubScreen.HOME
                    _viewerMediaId.value = null
                }
            }
        }
    }

    private fun startLockoutTickerIfNeeded(lockoutUntilMillis: Long) {
        val now = System.currentTimeMillis()
        if (lockoutUntilMillis <= now) {
            _lockoutRemainingSeconds.value = 0L
            return
        }
        viewModelScope.launch {
            while (true) {
                val remainingMs = lockoutUntilMillis - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    _lockoutRemainingSeconds.value = 0L
                    break
                }
                _lockoutRemainingSeconds.value = (remainingMs + 999L) / 1000L
                delay(500L)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setRecoveryFlowVisible(visible: Boolean) {
        _showRecoveryFlow.value = visible
        _authError.value = null
    }

    fun generateRecoveryKeyCandidate(): String = cryptoManager.generateRecoveryKey()

    fun setSuppressBackgroundLock(suppress: Boolean) {
        sessionManager.setSuppressNextBackgroundLock(suppress)
    }

    suspend fun prepareBiometricEnrollmentCipher(allowDeviceCredential: Boolean): Cipher? {
        return vaultRepository.prepareBiometricEnrollmentCipher(allowDeviceCredential)
    }

    suspend fun prepareBiometricUnlockCipher(): Cipher? {
        return vaultRepository.prepareBiometricUnlockCipher()
    }

    fun completeInitialSetup(
        pin: String,
        enableBiometric: Boolean,
        biometricCipher: Cipher?,
        enableDeviceCredentialFallback: Boolean,
        preparedRecoveryKey: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            try {
                val result = vaultRepository.initializeVault(
                    pin = pin,
                    enableBiometric = enableBiometric,
                    biometricCipher = biometricCipher,
                    enableDeviceCredentialFallback = enableDeviceCredentialFallback,
                    preparedRecoveryKey = preparedRecoveryKey
                )
                sessionManager.unlock(result.masterKey, AutoLockDuration.IMMEDIATE)
                _currentSubScreen.value = VaultSubScreen.HOME
                onComplete()
            } catch (t: Throwable) {
                _authError.value = t.message ?: "Failed to initialize Private Vault"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun unlockWithPin(pin: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            try {
                when (val result = vaultRepository.verifyAndUnlockWithPin(pin)) {
                    is VaultAuthResult.Success -> {
                        val currentSettings = vaultRepository.getSettings()
                        sessionManager.unlock(result.masterKey, currentSettings.autoLockDuration)
                    }
                    is VaultAuthResult.InvalidPin -> {
                        if (result.lockoutUntilMillis > System.currentTimeMillis()) {
                            startLockoutTickerIfNeeded(result.lockoutUntilMillis)
                            _authError.value = "Too many failed attempts. Temporarily locked."
                        } else {
                            _authError.value = "Incorrect PIN (${result.remainingAttempts} attempts remaining)"
                        }
                    }
                    is VaultAuthResult.LockedOut -> {
                        startLockoutTickerIfNeeded(result.lockoutUntilMillis)
                        _authError.value = "Vault temporarily locked due to failed attempts."
                    }
                    is VaultAuthResult.Error -> {
                        _authError.value = result.message
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun unlockWithBiometricCipher(cipher: Cipher) {
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            try {
                when (val result = vaultRepository.unlockWithBiometricCipher(cipher)) {
                    is VaultAuthResult.Success -> {
                        val currentSettings = vaultRepository.getSettings()
                        sessionManager.unlock(result.masterKey, currentSettings.autoLockDuration)
                    }
                    is VaultAuthResult.Error -> {
                        _authError.value = result.message
                    }
                    else -> {
                        _authError.value = "Biometric unlock failed. Please enter your PIN."
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun onBiometricPromptFailedOrInvalidated(message: String) {
        _authError.value = message
    }

    fun recoverWithKeyAndSetNewPin(recoveryKey: String, newPin: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            try {
                when (val result = vaultRepository.recoverWithKeyAndResetPin(recoveryKey, newPin)) {
                    is VaultAuthResult.Success -> {
                        val currentSettings = vaultRepository.getSettings()
                        sessionManager.unlock(result.masterKey, currentSettings.autoLockDuration)
                        _showRecoveryFlow.value = false
                        _statusMessage.value = "Vault recovered and new PIN set"
                    }
                    is VaultAuthResult.Error -> {
                        _authError.value = result.message
                    }
                    else -> {
                        _authError.value = "Recovery failed"
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun lockVaultNow() {
        sessionManager.lock()
    }

    // Navigation inside Vault
    fun openFolder(folderId: String) {
        _activeFolderId.value = folderId
        _currentSubScreen.value = VaultSubScreen.FOLDER_DETAIL
    }

    fun openImport(destinationFolderId: String? = null) {
        _importDestinationFolderId.value = destinationFolderId
        _importSummary.value = null
        _currentSubScreen.value = VaultSubScreen.IMPORT
    }

    fun openViewer(mediaId: String) {
        _viewerMediaId.value = mediaId
        _currentSubScreen.value = VaultSubScreen.VIEWER
    }

    fun openSettings() {
        _currentSubScreen.value = VaultSubScreen.SETTINGS
    }

    fun openSecurityAccess() {
        _currentSubScreen.value = VaultSubScreen.SECURITY_ACCESS
    }

    fun openAutoLock() {
        _currentSubScreen.value = VaultSubScreen.AUTO_LOCK
    }

    fun navigateBackInsideVault(): Boolean {
        return when (_currentSubScreen.value) {
            VaultSubScreen.VIEWER -> {
                _viewerMediaId.value = null
                _currentSubScreen.value = VaultSubScreen.FOLDER_DETAIL
                true
            }
            VaultSubScreen.IMPORT -> {
                if (_importProgress.value != null) {
                    cancelImport()
                }
                _currentSubScreen.value = if (_activeFolderId.value != null) {
                    VaultSubScreen.FOLDER_DETAIL
                } else {
                    VaultSubScreen.HOME
                }
                true
            }
            VaultSubScreen.SECURITY_ACCESS, VaultSubScreen.AUTO_LOCK -> {
                _currentSubScreen.value = VaultSubScreen.SETTINGS
                true
            }
            VaultSubScreen.FOLDER_DETAIL, VaultSubScreen.SETTINGS -> {
                _activeFolderId.value = null
                _currentSubScreen.value = VaultSubScreen.HOME
                true
            }
            VaultSubScreen.HOME -> false
        }
    }

    // Folder CRUD
    fun createCustomFolder(name: String) {
        viewModelScope.launch {
            vaultRepository.createCustomFolder(name)
                .onSuccess { _statusMessage.value = "Folder \"${it.name}\" created" }
                .onFailure { _statusMessage.value = it.message ?: "Unable to create folder" }
        }
    }

    fun renameCustomFolder(folderId: String, newName: String) {
        viewModelScope.launch {
            vaultRepository.renameCustomFolder(folderId, newName)
                .onSuccess { _statusMessage.value = "Folder renamed" }
                .onFailure { _statusMessage.value = it.message ?: "Unable to rename folder" }
        }
    }

    fun deleteCustomFolder(
        folderId: String,
        strategy: CustomFolderDeleteStrategy,
        targetFolderId: String? = null
    ) {
        viewModelScope.launch {
            vaultRepository.deleteCustomFolder(folderId, strategy, targetFolderId)
                .onSuccess {
                    if (_activeFolderId.value == folderId) {
                        _activeFolderId.value = null
                        _currentSubScreen.value = VaultSubScreen.HOME
                    }
                    _statusMessage.value = "Folder deleted"
                }
                .onFailure { _statusMessage.value = it.message ?: "Unable to delete folder" }
        }
    }

    // Import
    fun startImport(candidates: List<VaultImportCandidate>, destinationFolderId: String?) {
        val masterKey = sessionManager.getMasterKeyOrNull() ?: return
        if (candidates.isEmpty()) return
        cancelImportRequested = false
        viewModelScope.launch {
            _importSummary.value = null
            _importProgress.value = VaultImportProgress(1, candidates.size, candidates.first().displayName, 0f)
            val summary = vaultRepository.importMedia(
                candidates = candidates,
                destinationFolderId = destinationFolderId,
                masterKey = masterKey,
                onProgress = { progress -> _importProgress.value = progress },
                isCancelled = { cancelImportRequested }
            )
            _importProgress.value = null
            _importSummary.value = summary

            val contentUris = summary.successfulSourceUris.filter { it.startsWith("content://") }
            if (contentUris.isNotEmpty()) {
                _pendingOriginalDeleteUris.value = contentUris
            } else if (summary.importedItems.isNotEmpty()) {
                _statusMessage.value = "${summary.importedItems.size} item(s) encrypted in Vault"
                navigateBackInsideVault()
            } else if (summary.skippedDuplicateCount > 0) {
                _statusMessage.value = "${summary.skippedDuplicateCount} duplicate(s) skipped"
                navigateBackInsideVault()
            } else if (summary.errorMessage != null) {
                _statusMessage.value = summary.errorMessage
            }
        }
    }

    fun cancelImport() {
        cancelImportRequested = true
    }

    fun dismissOriginalDeletePrompt() {
        _pendingOriginalDeleteUris.value = emptyList()
        val summary = _importSummary.value
        _importSummary.value = null
        if (summary != null && summary.importedItems.isNotEmpty()) {
            val dupNote = if (summary.skippedDuplicateCount > 0) {
                " (${summary.skippedDuplicateCount} duplicate skipped)"
            } else ""
            _statusMessage.value = "${summary.importedItems.size} item(s) encrypted in Vault$dupNote"
        }
        navigateBackInsideVault()
    }

    // Media Actions
    fun moveMediaToFolder(mediaIds: List<String>, targetFolderId: String) {
        viewModelScope.launch {
            vaultRepository.moveMediaToFolder(mediaIds, targetFolderId)
                .onSuccess {
                    _statusMessage.value = "${mediaIds.size} item(s) moved"
                    if (_currentSubScreen.value == VaultSubScreen.VIEWER) {
                        navigateBackInsideVault()
                    }
                }
                .onFailure { _statusMessage.value = it.message ?: "Failed to move items" }
        }
    }

    fun toggleFavorite(mediaId: String) {
        viewModelScope.launch {
            vaultRepository.toggleFavorite(mediaId)
        }
    }

    fun deleteVaultMedia(mediaIds: List<String>) {
        viewModelScope.launch {
            vaultRepository.deleteVaultMedia(mediaIds)
                .onSuccess {
                    mediaIds.forEach { id ->
                        thumbnailBitmapCache.remove(id)
                        fullPhotoCache.remove(id)
                    }
                    _statusMessage.value = "${mediaIds.size} item(s) permanently deleted"
                    if (_currentSubScreen.value == VaultSubScreen.VIEWER) {
                        val remaining = activeFolderMedia.value.filterNot { it.id in mediaIds }
                        if (remaining.isEmpty()) {
                            navigateBackInsideVault()
                        } else {
                            _viewerMediaId.value = remaining.first().id
                        }
                    }
                }
                .onFailure { _statusMessage.value = it.message ?: "Failed to delete items" }
        }
    }

    fun exportMediaToGallery(mediaIds: List<String>, removeFromVault: Boolean) {
        val masterKey = sessionManager.getMasterKeyOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                vaultRepository.exportMediaToGallery(mediaIds, masterKey, removeFromVault)
                    .onSuccess { count ->
                        if (removeFromVault) {
                            mediaIds.forEach {
                                thumbnailBitmapCache.remove(it)
                                fullPhotoCache.remove(it)
                            }
                        }
                        _statusMessage.value = if (removeFromVault) {
                            "$count item(s) restored to gallery & removed from Vault"
                        } else {
                            "$count item(s) exported to gallery"
                        }
                        if (removeFromVault && _currentSubScreen.value == VaultSubScreen.VIEWER) {
                            val remaining = activeFolderMedia.value.filterNot { it.id in mediaIds }
                            if (remaining.isEmpty()) {
                                navigateBackInsideVault()
                            } else {
                                _viewerMediaId.value = remaining.first().id
                            }
                        }
                    }
                    .onFailure { _statusMessage.value = it.message ?: "Export failed" }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // Settings Actions
    fun setAutoLockDuration(duration: AutoLockDuration) {
        viewModelScope.launch {
            vaultRepository.setAutoLockDuration(duration)
            sessionManager.updateAutoLockDuration(duration)
            _statusMessage.value = "Auto-lock set to ${duration.label}"
        }
    }

    fun changePin(currentPin: String, newPin: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                when (val result = vaultRepository.changePin(currentPin, newPin)) {
                    is VaultAuthResult.Success -> {
                        _statusMessage.value = "Vault PIN updated"
                        onSuccess()
                    }
                    is VaultAuthResult.InvalidPin -> onError("Incorrect current PIN")
                    is VaultAuthResult.LockedOut -> onError("Too many attempts; try again later")
                    is VaultAuthResult.Error -> onError(result.message)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun enableBiometricWithCipher(cipher: Cipher, allowDeviceCredential: Boolean) {
        val masterKey = sessionManager.getMasterKeyOrNull() ?: return
        viewModelScope.launch {
            vaultRepository.enableBiometric(masterKey, cipher, allowDeviceCredential)
            _statusMessage.value = "Biometric unlock enabled"
        }
    }

    fun disableBiometric() {
        viewModelScope.launch {
            vaultRepository.disableBiometric()
            _statusMessage.value = "Biometric unlock disabled"
        }
    }

    fun setBiometricEnabled(enabled: Boolean, activity: androidx.fragment.app.FragmentActivity? = null) {
        if (!enabled) {
            disableBiometric()
        } else {
            viewModelScope.launch {
                val cipher = prepareBiometricEnrollmentCipher(allowDeviceCredential = false)
                if (cipher != null && activity != null) {
                    VaultBiometricHelper.authenticateWithCrypto(
                        activity = activity,
                        title = "Enable Biometric Unlock",
                        subtitle = "Authenticate with your fingerprint to enable biometric unlock",
                        negativeButtonText = "Cancel",
                        allowDeviceCredential = false,
                        cipher = cipher,
                        onSuccess = { authenticatedCipher ->
                            enableBiometricWithCipher(authenticatedCipher, allowDeviceCredential = false)
                        },
                        onError = { _, err ->
                            _statusMessage.value = err
                        },
                        onCancelled = {}
                    )
                } else {
                    _statusMessage.value = "Biometric hardware unavailable"
                }
            }
        }
    }

    fun setDeviceCredentialFallback(enabled: Boolean) {
        viewModelScope.launch {
            vaultRepository.setDeviceCredentialFallback(enabled)
        }
    }

    fun regenerateRecoveryKey(currentPin: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                vaultRepository.regenerateRecoveryKey(currentPin)
                    .onSuccess { key -> _newRecoveryKey.value = key }
                    .onFailure { _statusMessage.value = it.message ?: "Incorrect PIN" }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissNewRecoveryKey() {
        _newRecoveryKey.value = null
    }

    fun runIntegrityCheck() {
        val masterKey = sessionManager.getMasterKeyOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                _integrityReport.value = vaultRepository.verifyVaultIntegrity(masterKey)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissIntegrityReport() {
        _integrityReport.value = null
    }

    // Memory-only decryption helpers (never touch disk)
    suspend fun loadDecryptedThumbnail(media: VaultMedia): Bitmap? {
        thumbnailBitmapCache.get(media.id)?.let { return it }
        val masterKey = sessionManager.getMasterKeyOrNull() ?: return null
        return withContext(Dispatchers.IO) {
            val bytes = vaultRepository.decryptThumbnailBytes(media, masterKey) ?: return@withContext null
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap != null) {
                thumbnailBitmapCache.put(media.id, bitmap)
            }
            bitmap
        }
    }

    suspend fun loadDecryptedPhotoBytes(media: VaultMedia): ByteArray? {
        fullPhotoCache.get(media.id)?.let { return it }
        val masterKey = sessionManager.getMasterKeyOrNull() ?: return null
        val bytes = vaultRepository.decryptPhotoBytes(media, masterKey) ?: return null
        fullPhotoCache.put(media.id, bytes)
        return bytes
    }

    fun buildEncryptedVideoUri(media: VaultMedia): Uri {
        return Uri.Builder()
            .scheme("vault-media")
            .authority("encrypted")
            .appendPath(media.id)
            .build()
    }

    private fun clearDecryptedMemoryCaches() {
        thumbnailBitmapCache.evictAll()
        fullPhotoCache.evictAll()
    }

    override fun onCleared() {
        clearDecryptedMemoryCaches()
        super.onCleared()
    }
}
