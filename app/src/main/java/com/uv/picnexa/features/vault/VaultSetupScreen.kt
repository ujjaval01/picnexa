package com.uv.picnexa.features.vault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.uv.picnexa.R
import kotlinx.coroutines.launch
import javax.crypto.Cipher

private enum class SetupStep {
    CREATE_PIN,
    CONFIRM_PIN,
    BIOMETRIC_AND_SECURITY,
    RECOVERY_KEY
}

@Composable
fun VaultSetupScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val palette = rememberVaultPalette()
    val coroutineScope = rememberCoroutineScope()

    val isBusy by viewModel.isBusy.collectAsState()
    val authError by viewModel.authError.collectAsState()

    val capabilities = remember { VaultBiometricHelper.checkCapabilities(context) }

    var step by remember { mutableStateOf(SetupStep.CREATE_PIN) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinMismatchError by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    var enableBiometric by remember { mutableStateOf(capabilities.hasStrongBiometric) }
    var enableDeviceCredential by remember {
        mutableStateOf(capabilities.hasDeviceCredential && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
    }
    var verifiedBiometricCipher by remember { mutableStateOf<Cipher?>(null) }
    var biometricStatusMessage by remember { mutableStateOf<String?>(null) }

    val preparedRecoveryKey = remember { viewModel.generateRecoveryKeyCandidate() }
    var recoveryAcknowledged by remember { mutableStateOf(false) }

    val stepProgress = when (step) {
        SetupStep.CREATE_PIN -> 0.25f
        SetupStep.CONFIRM_PIN -> 0.50f
        SetupStep.BIOMETRIC_AND_SECURITY -> 0.75f
        SetupStep.RECOVERY_KEY -> 1.0f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    when (step) {
                        SetupStep.CREATE_PIN -> onBack()
                        SetupStep.CONFIRM_PIN -> {
                            confirmPin = ""
                            pinMismatchError = null
                            step = SetupStep.CREATE_PIN
                        }
                        SetupStep.BIOMETRIC_AND_SECURITY -> {
                            confirmPin = ""
                            step = SetupStep.CREATE_PIN
                        }
                        SetupStep.RECOVERY_KEY -> step = SetupStep.BIOMETRIC_AND_SECURITY
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = palette.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = stringResource(R.string.vault_setup_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = stringResource(R.string.vault_security_badge),
                    fontSize = 11.sp,
                    color = palette.accent,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        LinearProgressIndicator(
            progress = { stepProgress },
            color = palette.accent,
            trackColor = palette.cardBorder,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(4.dp)
                .clip(CircleShape)
        )

        AnimatedContent(
            targetState = step,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "setupStepTransition"
        ) { currentStep ->
            when (currentStep) {
                SetupStep.CREATE_PIN, SetupStep.CONFIRM_PIN -> {
                    val isConfirm = currentStep == SetupStep.CONFIRM_PIN
                    val activePin = if (isConfirm) confirmPin else firstPin

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = CircleShape,
                                color = palette.accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = stringResource(
                                    if (isConfirm) R.string.vault_pin_confirm else R.string.vault_pin_title
                                ),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.vault_setup_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(28.dp))

                            PinDotsRow(
                                totalDigits = 6,
                                filledCount = activePin.length,
                                shakeTrigger = shakeTrigger,
                                accentColor = palette.accent,
                                emptyColor = palette.cardBorder
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = pinMismatchError ?: " ",
                                color = palette.danger,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        VaultPinKeypad(
                            enabled = !isBusy,
                            showBiometricButton = false,
                            palette = palette,
                            onDigit = { digit ->
                                pinMismatchError = null
                                if (!isConfirm) {
                                    if (firstPin.length < 6) {
                                        firstPin += digit
                                        if (firstPin.length == 6) {
                                            confirmPin = ""
                                            step = SetupStep.CONFIRM_PIN
                                        }
                                    }
                                } else {
                                    if (confirmPin.length < 6) {
                                        confirmPin += digit
                                        if (confirmPin.length == 6) {
                                            if (confirmPin == firstPin) {
                                                step = SetupStep.BIOMETRIC_AND_SECURITY
                                            } else {
                                                pinMismatchError = context.getString(R.string.vault_pin_mismatch)
                                                confirmPin = ""
                                                shakeTrigger++
                                            }
                                        }
                                    }
                                }
                            },
                            onBackspace = {
                                pinMismatchError = null
                                if (!isConfirm) {
                                    if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
                                } else {
                                    if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                                }
                            },
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }

                SetupStep.BIOMETRIC_AND_SECURITY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = palette.accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Biometric & Device Lock",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Use Android Keystore hardware-backed biometric authentication for instant unlock while keeping your master key protected.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = null,
                                        tint = palette.accent
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.vault_biometric_title),
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (capabilities.hasStrongBiometric) {
                                                stringResource(R.string.vault_biometric_body)
                                            } else {
                                                "No strong biometric enrolled on this device."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Switch(
                                        checked = enableBiometric && capabilities.hasStrongBiometric,
                                        enabled = capabilities.hasStrongBiometric,
                                        onCheckedChange = { checked ->
                                            enableBiometric = checked
                                            verifiedBiometricCipher = null
                                            biometricStatusMessage = null
                                        }
                                    )
                                }
                            }

                            if (capabilities.hasDeviceCredential && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.cardBg,
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = palette.gold
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.vault_device_credential_title),
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = stringResource(R.string.vault_device_credential_body),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                        Switch(
                                            checked = enableDeviceCredential,
                                            enabled = enableBiometric && capabilities.hasStrongBiometric,
                                            onCheckedChange = {
                                                enableDeviceCredential = it
                                                verifiedBiometricCipher = null
                                                biometricStatusMessage = null
                                            }
                                        )
                                    }
                                }
                            }

                            if (verifiedBiometricCipher != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.success,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Biometric Keystore key verified",
                                        color = palette.success,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            biometricStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    color = palette.danger,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (enableBiometric && capabilities.hasStrongBiometric && verifiedBiometricCipher == null && activity != null) {
                                    coroutineScope.launch {
                                        val cipher = viewModel.prepareBiometricEnrollmentCipher(enableDeviceCredential)
                                        if (cipher == null) {
                                            biometricStatusMessage = "Could not initialize Keystore biometric key. Continuing with PIN only."
                                            enableBiometric = false
                                            step = SetupStep.RECOVERY_KEY
                                        } else {
                                            viewModel.setSuppressBackgroundLock(true)
                                            VaultBiometricHelper.authenticateWithCrypto(
                                                activity = activity,
                                                title = "Enable Biometric Unlock",
                                                subtitle = "Confirm biometrics to bind your Vault encryption key",
                                                negativeButtonText = "Skip Biometrics",
                                                allowDeviceCredential = enableDeviceCredential,
                                                cipher = cipher,
                                                onSuccess = { authedCipher ->
                                                    viewModel.setSuppressBackgroundLock(false)
                                                    verifiedBiometricCipher = authedCipher
                                                    biometricStatusMessage = null
                                                    step = SetupStep.RECOVERY_KEY
                                                },
                                                onError = { _, err ->
                                                    viewModel.setSuppressBackgroundLock(false)
                                                    biometricStatusMessage = err
                                                },
                                                onCancelled = {
                                                    viewModel.setSuppressBackgroundLock(false)
                                                    enableBiometric = false
                                                    verifiedBiometricCipher = null
                                                    step = SetupStep.RECOVERY_KEY
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    step = SetupStep.RECOVERY_KEY
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_next),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                SetupStep.RECOVERY_KEY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = palette.gold.copy(alpha = 0.16f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Key,
                                        contentDescription = null,
                                        tint = palette.gold,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.vault_recovery_title),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.danger.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = palette.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.vault_recovery_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = preparedRecoveryKey,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 24.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Vault Recovery Key", preparedRecoveryKey))
                                            Toast.makeText(context, context.getString(R.string.vault_recovery_copied), Toast.LENGTH_SHORT).show()
                                        },
                                        shape = CircleShape,
                                        color = palette.accent.copy(alpha = 0.15f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.vault_recovery_copy),
                                                color = palette.accent,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { recoveryAcknowledged = !recoveryAcknowledged }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = recoveryAcknowledged,
                                    onCheckedChange = { recoveryAcknowledged = it }
                                )
                                Text(
                                    text = stringResource(R.string.vault_recovery_acknowledge),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }

                            authError?.let { err ->
                                Text(
                                    text = err,
                                    color = palette.danger,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                viewModel.completeInitialSetup(
                                    pin = firstPin,
                                    enableBiometric = enableBiometric && verifiedBiometricCipher != null,
                                    biometricCipher = verifiedBiometricCipher,
                                    enableDeviceCredentialFallback = enableDeviceCredential,
                                    preparedRecoveryKey = preparedRecoveryKey,
                                    onComplete = {}
                                )
                            },
                            enabled = recoveryAcknowledged && !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Create Private Vault",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
