package com.uv.picnexa.features.vault

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import javax.crypto.Cipher

data class BiometricCapabilities(
    val hasStrongBiometric: Boolean,
    val hasDeviceCredential: Boolean
) {
    val canUseBiometricOrFallback: Boolean
        get() = hasStrongBiometric || hasDeviceCredential
}

object VaultBiometricHelper {

    fun checkCapabilities(context: Context): BiometricCapabilities {
        val manager = BiometricManager.from(context)
        val strongStatus = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        val deviceCredStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION")
            manager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        }
        return BiometricCapabilities(
            hasStrongBiometric = strongStatus == BiometricManager.BIOMETRIC_SUCCESS,
            hasDeviceCredential = deviceCredStatus == BiometricManager.BIOMETRIC_SUCCESS
        )
    }

    fun authenticateWithCrypto(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        allowDeviceCredential: Boolean,
        cipher: Cipher,
        onSuccess: (Cipher) -> Unit,
        onError: (errorCode: Int, message: String) -> Unit,
        onCancelled: () -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                val authedCipher = result.cryptoObject?.cipher
                if (authedCipher != null) {
                    onSuccess(authedCipher)
                } else {
                    onError(-1, "Biometric cryptographic object unavailable")
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED -> onCancelled()
                    else -> onError(errorCode, errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // System prompt keeps dialog open for retry; no hard failure yet
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (allowDeviceCredential && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            builder.setNegativeButtonText(negativeButtonText)
        }

        prompt.authenticate(builder.build(), BiometricPrompt.CryptoObject(cipher))
    }
}
