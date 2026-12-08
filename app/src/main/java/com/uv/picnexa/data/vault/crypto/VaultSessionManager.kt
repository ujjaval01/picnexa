package com.uv.picnexa.data.vault.crypto

import com.uv.picnexa.domain.vault.model.AutoLockDuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the decrypted Vault Master Key strictly in volatile RAM while unlocked.
 * Tracks background/screen-off timestamps and enforces configured auto-lock durations.
 */
@Singleton
class VaultSessionManager @Inject constructor() {

    private var activeMasterKey: SecretKey? = null
    private var backgroundedAtMillis: Long? = null
    private var suppressNextBackgroundLock: Boolean = false
    private var configuredDuration: AutoLockDuration = AutoLockDuration.IMMEDIATE

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Synchronized
    fun unlock(masterKey: SecretKey, autoLockDuration: AutoLockDuration) {
        activeMasterKey = masterKey
        configuredDuration = autoLockDuration
        backgroundedAtMillis = null
        suppressNextBackgroundLock = false
        _isUnlocked.value = true
    }

    @Synchronized
    fun updateAutoLockDuration(duration: AutoLockDuration) {
        configuredDuration = duration
    }

    @Synchronized
    fun getMasterKeyOrNull(): SecretKey? {
        return if (_isUnlocked.value) activeMasterKey else null
    }

    @Synchronized
    fun lock() {
        try {
            activeMasterKey?.destroy()
        } catch (_: Exception) {
        }
        activeMasterKey = null
        backgroundedAtMillis = null
        suppressNextBackgroundLock = false
        _isUnlocked.value = false
    }

    /**
     * Suppresses background auto-lock for a single intentional system prompt (e.g., MediaStore
     * createDeleteRequest confirmation or BiometricPrompt) launched from inside the Vault.
     */
    @Synchronized
    fun setSuppressNextBackgroundLock(suppress: Boolean) {
        suppressNextBackgroundLock = suppress
    }

    @Synchronized
    fun onAppBackgrounded(nowMillis: Long = System.currentTimeMillis()) {
        if (!_isUnlocked.value) return
        if (suppressNextBackgroundLock) {
            return
        }
        if (configuredDuration == AutoLockDuration.IMMEDIATE) {
            lock()
        } else if (backgroundedAtMillis == null) {
            backgroundedAtMillis = nowMillis
        }
    }

    @Synchronized
    fun onScreenOff() {
        if (_isUnlocked.value) {
            lock()
        }
    }

    @Synchronized
    fun onAppForegrounded(nowMillis: Long = System.currentTimeMillis()) {
        if (!_isUnlocked.value) return
        if (suppressNextBackgroundLock) {
            suppressNextBackgroundLock = false
            backgroundedAtMillis = null
            return
        }
        val bgTime = backgroundedAtMillis ?: return
        val elapsed = nowMillis - bgTime
        backgroundedAtMillis = null
        if (elapsed >= configuredDuration.millis) {
            lock()
        }
    }
}
