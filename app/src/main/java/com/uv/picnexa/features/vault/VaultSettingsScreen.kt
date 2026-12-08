package com.uv.picnexa.features.vault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.domain.vault.model.AutoLockDuration

private val PremiumPurpleStart = Color(0xFFD5B56E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSettingsScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val dark = isDarkTheme()

    val settings by viewModel.settings.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val newRecoveryKey by viewModel.newRecoveryKey.collectAsState()

    var showChangePinDialog by remember { mutableStateOf(false) }
    var showRecoveryKeySheet by remember { mutableStateOf(false) }
    var showRegeneratePromptDialog by remember { mutableStateOf(false) }
    var showStorageSheet by remember { mutableStateOf(false) }

    val bgColor = if (dark) Color(0xFF0F0C1B) else Color(0xFFFAF8FF)
    val cardBg = if (dark) Color(0xFF1B172C) else Color.White
    val cardBorder = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFFECE7F8)
    val textPrimary = if (dark) Color.White else Color(0xFF1B172C)
    val textSecondary = if (dark) Color.White.copy(alpha = 0.62f) else Color(0xFF6B657B)
    val dividerColor = if (dark) Color.White.copy(alpha = 0.08f) else Color(0xFFECE7F8)

    val autoLockLabel = when (settings.autoLockDuration) {
        AutoLockDuration.IMMEDIATE -> "Immediately"
        AutoLockDuration.THIRTY_SECONDS -> "After 30 seconds"
        AutoLockDuration.ONE_MINUTE -> "After 1 minute"
        AutoLockDuration.FIVE_MINUTES -> "After 5 minutes"
    }

    val totalMediaCount = stats.photoCount + stats.videoCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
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
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = textPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Vault Settings",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Main Settings Card Container (Matching Reference Image 2)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // 1. Security & Access
                    PremiumSettingsRowItem(
                        icon = Icons.Default.Shield,
                        title = "Security & Access",
                        subtitle = "PIN, Biometric, Recovery",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        dark = dark,
                        onClick = { viewModel.openSecurityAccess() }
                    )

                    HorizontalDivider(color = dividerColor)

                    // 2. Auto-Lock
                    PremiumSettingsRowItem(
                        icon = Icons.Default.Timer,
                        title = "Auto-Lock",
                        subtitle = autoLockLabel,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        dark = dark,
                        onClick = { viewModel.openAutoLock() }
                    )

                    HorizontalDivider(color = dividerColor)

                    // 3. Change PIN
                    PremiumSettingsRowItem(
                        icon = Icons.Default.Password,
                        title = "Change PIN",
                        subtitle = "Update 6-digit vault PIN",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        dark = dark,
                        onClick = { showChangePinDialog = true }
                    )

                    HorizontalDivider(color = dividerColor)

                    // 4. Biometric Unlock Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (dark) Color(0xFF28223B) else Color(0xFFEDE7F6))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = PremiumPurpleStart,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Biometric Unlock",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Use fingerprint or face to open",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        Switch(
                            checked = settings.biometricEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.setBiometricEnabled(isChecked, activity)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PremiumPurpleStart,
                                uncheckedThumbColor = Color(0xFF6B6578),
                                uncheckedTrackColor = if (dark) Color(0xFF332D48) else Color(0xFFE2DCF0)
                            )
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // 5. Recovery Key
                    PremiumSettingsRowItem(
                        icon = Icons.Default.Key,
                        title = "Recovery Key",
                        subtitle = "View or generate new key",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        dark = dark,
                        onClick = { showRecoveryKeySheet = true }
                    )

                    HorizontalDivider(color = dividerColor)

                    // 6. Vault Storage
                    PremiumSettingsRowItem(
                        icon = Icons.Default.Storage,
                        title = "Vault Storage",
                        subtitle = "$totalMediaCount items • ${formatVaultBytes(stats.totalSizeBytes)}",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        dark = dark,
                        onClick = { showStorageSheet = true }
                    )
                }
            }
        }

        // Change PIN Dialog
        if (showChangePinDialog) {
            ChangePinDialog(
                viewModel = viewModel,
                onDismiss = { showChangePinDialog = false }
            )
        }

        // Recovery Key Bottom Sheet
        if (showRecoveryKeySheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showRecoveryKeySheet = false },
                sheetState = sheetState,
                containerColor = if (dark) Color(0xFF1C1A29) else Color(0xFFFAF8F2),
                contentColor = textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Recovery Key",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PremiumPurpleStart
                    )
                    Text(
                        text = "Keep this 24-character backup key safe. You will need it to unlock your vault if you ever forget your PIN.",
                        fontSize = 13.sp,
                        color = textSecondary
                    )

                    val keyToDisplay = newRecoveryKey
                    if (!keyToDisplay.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (dark) Color(0xFF28223B) else Color(0xFFEDE7F6),
                            border = BorderStroke(1.dp, PremiumPurpleStart.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = keyToDisplay,
                                    fontSize = 15.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Recovery Key", keyToDisplay))
                                        Toast.makeText(context, "Recovery key copied to clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = PremiumPurpleStart
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { showRegeneratePromptDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = PremiumPurpleStart
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate New Recovery Key", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Regenerate Recovery Key Prompt Dialog
        if (showRegeneratePromptDialog) {
            var pinInput by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showRegeneratePromptDialog = false },
                title = { Text("Generate New Recovery Key", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Enter your current 6-digit PIN to re-encrypt and generate a new recovery key:", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinInput = it },
                            label = { Text("6-Digit PIN") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (pinInput.length == 6) {
                                viewModel.regenerateRecoveryKey(pinInput)
                                showRegeneratePromptDialog = false
                            }
                        }
                    ) {
                        Text("Generate Key", color = PremiumPurpleStart, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRegeneratePromptDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Storage Breakdown Sheet
        if (showStorageSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showStorageSheet = false },
                sheetState = sheetState,
                containerColor = if (dark) Color(0xFF1C1A29) else Color(0xFFFAF8F2),
                contentColor = textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Vault Storage Breakdown",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PremiumPurpleStart
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Encrypted Files:", fontSize = 14.sp, color = textSecondary)
                        Text("$totalMediaCount items", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Photos Count:", fontSize = 14.sp, color = textSecondary)
                        Text("${stats.photoCount} photos", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Videos Count:", fontSize = 14.sp, color = textSecondary)
                        Text("${stats.videoCount} videos", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Encrypted Size:", fontSize = 14.sp, color = textSecondary)
                        Text(formatVaultBytes(stats.totalSizeBytes), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PremiumPurpleStart)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showStorageSheet = false },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumSettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    textPrimary: Color,
    textSecondary: Color,
    dark: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (dark) Color(0xFF28223B) else Color(0xFFEDE7F6))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PremiumPurpleStart,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = textSecondary
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ChangePinDialog(
    viewModel: VaultViewModel,
    onDismiss: () -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (step) {
                    1 -> "Enter Current PIN"
                    2 -> "Enter New 6-Digit PIN"
                    else -> "Confirm New PIN"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                if (errorText != null) {
                    Text(errorText!!, color = Color(0xFFEF4444), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = when (step) {
                        1 -> oldPin
                        2 -> newPin
                        else -> confirmPin
                    },
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            when (step) {
                                1 -> oldPin = input
                                2 -> newPin = input
                                else -> confirmPin = input
                            }
                        }
                    },
                    label = { Text("6-Digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (step) {
                        1 -> {
                            if (oldPin.length == 6) {
                                step = 2
                                errorText = null
                            } else {
                                errorText = "PIN must be 6 digits"
                            }
                        }
                        2 -> {
                            if (newPin.length == 6) {
                                step = 3
                                errorText = null
                            } else {
                                errorText = "PIN must be 6 digits"
                            }
                        }
                        3 -> {
                            if (confirmPin != newPin) {
                                errorText = "PINs do not match"
                            } else {
                                viewModel.changePin(
                                    currentPin = oldPin,
                                    newPin = newPin,
                                    onSuccess = { onDismiss() },
                                    onError = { err -> errorText = err }
                                )
                            }
                        }
                    }
                }
            ) {
                Text("Next", color = PremiumPurpleStart, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
