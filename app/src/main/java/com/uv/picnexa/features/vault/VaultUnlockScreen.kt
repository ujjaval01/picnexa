package com.uv.picnexa.features.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.uv.picnexa.R
import kotlinx.coroutines.launch

@Composable
fun VaultUnlockScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    onOpenRecovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val palette = rememberVaultPalette()
    val coroutineScope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val lockoutRemainingSeconds by viewModel.lockoutRemainingSeconds.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var pinInput by remember { mutableStateOf("") }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var autoPromptedBiometric by remember { mutableStateOf(false) }

    val capabilities = remember { VaultBiometricHelper.checkCapabilities(context) }
    val showBiometric = settings.biometricEnabled && capabilities.hasStrongBiometric

    fun launchBiometricPrompt() {
        if (!showBiometric || activity == null) return
        coroutineScope.launch {
            val cipher = viewModel.prepareBiometricUnlockCipher()
            if (cipher == null) {
                viewModel.onBiometricPromptFailedOrInvalidated(
                    "Biometric credentials changed or unavailable. Unlock with your PIN."
                )
                return@launch
            }
            viewModel.setSuppressBackgroundLock(true)
            VaultBiometricHelper.authenticateWithCrypto(
                activity = activity,
                title = context.getString(R.string.vault_unlock),
                subtitle = context.getString(R.string.vault_biometric_body),
                negativeButtonText = "Use PIN",
                allowDeviceCredential = settings.deviceCredentialFallbackEnabled,
                cipher = cipher,
                onSuccess = { authedCipher ->
                    viewModel.setSuppressBackgroundLock(false)
                    viewModel.unlockWithBiometricCipher(authedCipher)
                },
                onError = { _, message ->
                    viewModel.setSuppressBackgroundLock(false)
                    viewModel.onBiometricPromptFailedOrInvalidated(message)
                },
                onCancelled = {
                    viewModel.setSuppressBackgroundLock(false)
                }
            )
        }
    }

    LaunchedEffect(showBiometric) {
        if (showBiometric && !autoPromptedBiometric && lockoutRemainingSeconds == 0L) {
            autoPromptedBiometric = true
            launchBiometricPrompt()
        }
    }

    LaunchedEffect(authError) {
        if (authError != null) {
            pinInput = ""
            shakeTrigger++
        }
    }

    val isLockedOut = lockoutRemainingSeconds > 0L

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = palette.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.vault_locked),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = stringResource(R.string.vault_locked),
                                tint = palette.accent,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.vault_pin_enter),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.vault_security_badge),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(26.dp))

                PinDotsRow(
                    totalDigits = 6,
                    filledCount = pinInput.length,
                    shakeTrigger = shakeTrigger,
                    accentColor = palette.accent,
                    emptyColor = palette.cardBorder
                )

                Spacer(modifier = Modifier.height(14.dp))

                val statusMsg = when {
                    isLockedOut -> stringResource(R.string.vault_lockout_message, lockoutRemainingSeconds.toInt())
                    authError != null -> authError!!
                    else -> " "
                }
                Text(
                    text = statusMsg,
                    color = if (isLockedOut || authError != null) palette.danger else palette.textSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VaultPinKeypad(
                    enabled = !isBusy && !isLockedOut,
                    showBiometricButton = showBiometric,
                    palette = palette,
                    onDigit = { digit ->
                        viewModel.clearAuthError()
                        if (pinInput.length < 6) {
                            pinInput += digit
                            if (pinInput.length == 6) {
                                viewModel.unlockWithPin(pinInput)
                            }
                        }
                    },
                    onBackspace = {
                        viewModel.clearAuthError()
                        if (pinInput.isNotEmpty()) {
                            pinInput = pinInput.dropLast(1)
                        }
                    },
                    onBiometricClick = { launchBiometricPrompt() }
                )

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(onClick = onOpenRecovery) {
                    Text(
                        text = stringResource(R.string.vault_forgot_pin),
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
