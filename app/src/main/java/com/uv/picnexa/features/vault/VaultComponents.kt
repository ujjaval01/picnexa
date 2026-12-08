package com.uv.picnexa.features.vault

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uv.picnexa.R
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.domain.vault.model.CustomFolderDeleteStrategy
import com.uv.picnexa.domain.vault.model.VaultFolder
import com.uv.picnexa.domain.vault.model.VaultFolderType
import com.uv.picnexa.domain.vault.model.VaultMedia
import com.uv.picnexa.domain.vault.model.VaultMediaType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class VaultPalette(
    val bg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val gold: Color,
    val danger: Color,
    val success: Color,
    val keyBg: Color
)

@Composable
fun rememberVaultPalette(): VaultPalette {
    val dark = isDarkTheme()
    val gold = brandGold()
    return remember(dark, gold) {
        if (dark) {
            VaultPalette(
                bg = Color(0xFF0A0910),
                cardBg = Color(0xFF161522).copy(alpha = 0.92f),
                cardBorder = Color.White.copy(alpha = 0.12f),
                textPrimary = Color.White,
                textSecondary = Color.White.copy(alpha = 0.68f),
                accent = Color(0xFFD5B56E),
                gold = gold,
                danger = Color(0xFFF05574),
                success = Color(0xFF10B981),
                keyBg = Color(0xFF211F32)
            )
        } else {
            VaultPalette(
                bg = Color(0xFFF7F5FB),
                cardBg = Color.White,
                cardBorder = Color(0xFFE5E1F0),
                textPrimary = Color(0xFF171622),
                textSecondary = Color(0xFF5D5B6B),
                accent = Color(0xFFC49332),
                gold = gold,
                danger = Color(0xFFD6385B),
                success = Color(0xFF0E9F6E),
                keyBg = Color(0xFFECE8F7)
            )
        }
    }
}

@Composable
fun PinDotsRow(
    totalDigits: Int = 6,
    filledCount: Int,
    shakeTrigger: Int = 0,
    accentColor: Color,
    emptyColor: Color,
    modifier: Modifier = Modifier
) {
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val offsets = listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)
            offsets.forEach { target ->
                offsetX.animateTo(target, tween(45))
            }
        }
    }

    Row(
        modifier = modifier.offset { IntOffset(offsetX.value.roundToInt(), 0) },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalDigits) { index ->
            val filled = index < filledCount
            val dotColor by animateColorAsState(
                targetValue = if (filled) accentColor else emptyColor,
                animationSpec = tween(150),
                label = "pinDotColor"
            )
            val scale by animateFloatAsState(
                targetValue = if (filled) 1.18f else 1.0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pinDotScale"
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .scale(scale)
                    .background(dotColor, CircleShape)
            )
        }
    }
}

@Composable
fun VaultPinKeypad(
    enabled: Boolean = true,
    showBiometricButton: Boolean = false,
    palette: VaultPalette,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("BIO", "0", "DEL")
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { key ->
                    when (key) {
                        "BIO" -> {
                            if (showBiometricButton) {
                                Surface(
                                    onClick = {
                                        if (enabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onBiometricClick()
                                        }
                                    },
                                    enabled = enabled,
                                    shape = CircleShape,
                                    color = palette.accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = stringResource(R.string.vault_biometric_title),
                                            tint = palette.accent,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.size(68.dp))
                            }
                        }

                        "DEL" -> {
                            Surface(
                                onClick = {
                                    if (enabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBackspace()
                                    }
                                },
                                enabled = enabled,
                                shape = CircleShape,
                                color = palette.keyBg.copy(alpha = 0.6f),
                                modifier = Modifier.size(68.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                onClick = {
                                    if (enabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDigit(key)
                                    }
                                },
                                enabled = enabled,
                                shape = CircleShape,
                                color = palette.keyBg,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier.size(68.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultEncryptedThumbnail(
    media: VaultMedia,
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier,
    showPlayFallback: Boolean = true
) {
    var bitmap by remember(media.id) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(media.id) { mutableStateOf(false) }
    var isLoading by remember(media.id) { mutableStateOf(true) }

    LaunchedEffect(media.id) {
        isLoading = true
        loadFailed = false
        val decoded = viewModel.loadDecryptedThumbnail(media)
        bitmap = decoded
        loadFailed = decoded == null
        isLoading = false
    }

    Box(
        modifier = modifier.background(Color(0xFF1E1C2A)),
        contentAlignment = Alignment.Center
    ) {
        val currentBitmap = bitmap
        when {
            currentBitmap != null -> {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = media.originalFileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = brandGold()
                )
            }
            loadFailed && media.mediaType == VaultMediaType.VIDEO && showPlayFallback -> {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = media.originalFileName,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(32.dp)
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = stringResource(R.string.vault_corrupted_file),
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun VaultFolderIconBox(
    folderType: VaultFolderType,
    palette: VaultPalette,
    modifier: Modifier = Modifier
) {
    val icon = when (folderType) {
        VaultFolderType.DEFAULT_PHOTOS -> Icons.Default.PhotoLibrary
        VaultFolderType.DEFAULT_VIDEOS -> Icons.Default.VideoLibrary
        VaultFolderType.CUSTOM -> Icons.Default.Folder
    }
    val tint = when (folderType) {
        VaultFolderType.DEFAULT_PHOTOS -> palette.accent
        VaultFolderType.DEFAULT_VIDEOS -> Color(0xFF4CA6FF)
        VaultFolderType.CUSTOM -> palette.gold
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun CreateOrRenameFolderDialog(
    title: String,
    initialName: String = "",
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 48) name = it },
                label = { Text(stringResource(R.string.vault_folder_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun DeleteCustomFolderDialog(
    folder: VaultFolder,
    otherFolders: List<VaultFolder>,
    onDismiss: () -> Unit,
    onConfirm: (CustomFolderDeleteStrategy, String?) -> Unit
) {
    var selectedStrategy by remember { mutableStateOf(CustomFolderDeleteStrategy.MOVE_TO_DEFAULTS) }
    var selectedTargetFolderId by remember(otherFolders) {
        mutableStateOf(otherFolders.firstOrNull()?.id)
    }
    var confirmPermanentDeleteStep by remember { mutableStateOf(false) }

    if (folder.mediaCount == 0) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.vault_delete_folder), fontWeight = FontWeight.Bold) },
            text = { Text("Delete empty folder \"${folder.name}\"?") },
            confirmButton = {
                Button(
                    onClick = { onConfirm(CustomFolderDeleteStrategy.DELETE_ALL_MEDIA, null) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD6385B))
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
        return
    }

    if (confirmPermanentDeleteStep) {
        AlertDialog(
            onDismissRequest = { confirmPermanentDeleteStep = false },
            title = { Text(stringResource(R.string.dialog_delete_permanent_title), fontWeight = FontWeight.Bold) },
            text = {
                Text("This will permanently erase \"${folder.name}\" and all ${folder.mediaCount} encrypted item(s) inside it. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = { onConfirm(CustomFolderDeleteStrategy.DELETE_ALL_MEDIA, null) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD6385B))
                ) {
                    Text(stringResource(R.string.vault_delete_folder_and_media))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPermanentDeleteStep = false }) {
                    Text(stringResource(R.string.action_back))
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.vault_delete_folder_contents_title, folder.name),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.vault_delete_folder_contents_body, folder.mediaCount),
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedStrategy = CustomFolderDeleteStrategy.MOVE_TO_DEFAULTS }
                        .padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = selectedStrategy == CustomFolderDeleteStrategy.MOVE_TO_DEFAULTS,
                        onClick = { selectedStrategy = CustomFolderDeleteStrategy.MOVE_TO_DEFAULTS }
                    )
                    Text(
                        text = stringResource(R.string.vault_move_to_defaults),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (otherFolders.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedStrategy = CustomFolderDeleteStrategy.MOVE_TO_TARGET_FOLDER }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = selectedStrategy == CustomFolderDeleteStrategy.MOVE_TO_TARGET_FOLDER,
                            onClick = { selectedStrategy = CustomFolderDeleteStrategy.MOVE_TO_TARGET_FOLDER }
                        )
                        Text(
                            text = stringResource(R.string.vault_move_to_folder),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (selectedStrategy == CustomFolderDeleteStrategy.MOVE_TO_TARGET_FOLDER) {
                        Column(modifier = Modifier.padding(start = 32.dp)) {
                            otherFolders.forEach { target ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedTargetFolderId = target.id }
                                        .padding(vertical = 2.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedTargetFolderId == target.id,
                                        onClick = { selectedTargetFolderId = target.id }
                                    )
                                    Text(
                                        text = target.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedStrategy = CustomFolderDeleteStrategy.DELETE_ALL_MEDIA }
                        .padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = selectedStrategy == CustomFolderDeleteStrategy.DELETE_ALL_MEDIA,
                        onClick = { selectedStrategy = CustomFolderDeleteStrategy.DELETE_ALL_MEDIA }
                    )
                    Text(
                        text = stringResource(R.string.vault_delete_folder_and_media),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD6385B)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedStrategy == CustomFolderDeleteStrategy.DELETE_ALL_MEDIA) {
                        confirmPermanentDeleteStep = true
                    } else {
                        onConfirm(selectedStrategy, selectedTargetFolderId)
                    }
                }
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun MoveToFolderDialog(
    folders: List<VaultFolder>,
    excludeFolderId: String? = null,
    onDismiss: () -> Unit,
    onSelectFolder: (VaultFolder) -> Unit
) {
    val available = remember(folders, excludeFolderId) {
        folders.filter { it.id != excludeFolderId }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to Vault Folder", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                available.forEach { folder ->
                    Surface(
                        onClick = { onSelectFolder(folder) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when (folder.folderType) {
                                        VaultFolderType.DEFAULT_PHOTOS -> Icons.Default.PhotoLibrary
                                        VaultFolderType.DEFAULT_VIDEOS -> Icons.Default.VideoLibrary
                                        VaultFolderType.CUSTOM -> Icons.Default.Folder
                                    },
                                    contentDescription = null,
                                    tint = brandGold(),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = folder.name, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "${folder.mediaCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

fun formatVaultBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.getDefault(), "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.getDefault(), "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.getDefault(), "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

fun formatVaultDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val sec = totalSec % 60
    val min = (totalSec / 60) % 60
    val hr = totalSec / 3600
    return if (hr > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hr, min, sec)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", min, sec)
    }
}

fun formatVaultDate(millis: Long): String {
    if (millis <= 0L) return ""
    val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return fmt.format(Date(millis))
}
