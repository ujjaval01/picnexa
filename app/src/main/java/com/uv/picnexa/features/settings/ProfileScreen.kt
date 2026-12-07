package com.uv.picnexa.features.settings

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.uv.picnexa.core.theme.AppThemeController
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.data.media.MediaStorageHelper
import java.io.File
import java.io.FileOutputStream

private val SettingsPurple = Color(0xFF8C5CFF)
private val SettingsBlue = Color(0xFF4CA6FF)
private val SettingsRed = Color(0xFFF05574)
private val SettingsAmber = Color(0xFFF5A623)
private val SettingsTeal = Color(0xFF39C6B4)
private val SettingsIndigo = Color(0xFF696EFF)

private const val PREFS_NAME = "picnexa_user_settings"
private const val KEY_USER_NAME = "user_name"
private const val KEY_AVATAR_PATH = "avatar_path"

private fun getUserName(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(KEY_USER_NAME, "User") ?: "User"
}

private fun saveUserName(context: Context, name: String) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_USER_NAME, name).apply()
}

private fun getAvatarPath(context: Context): String? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(KEY_AVATAR_PATH, null)
}

private fun saveAvatarPath(context: Context, path: String) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_AVATAR_PATH, path).apply()
}

private enum class InfoSheetType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS("Terms and Conditions"),
    ABOUT("About Picnexa")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onSettingsClick: () -> Unit,
    onVaultClick: () -> Unit,
    onStorageClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onTrashClick: () -> Unit,
    onPhotosOnlyClick: () -> Unit = {},
    onVideosOnlyClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isDarkTheme()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }

    val activeMedia by LocalGalleryStore.activeMedia.collectAsState()
    val trashMedia by LocalGalleryStore.trashMedia.collectAsState()

    val totalPhotosCount = activeMedia.count { !it.isVideo }
    val totalVideosCount = activeMedia.count { it.isVideo }
    val totalTrashCount = trashMedia.size

    // User Name State (Default "User")
    var userName by remember { mutableStateOf(getUserName(context)) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInputText by remember { mutableStateOf(userName) }

    // User Avatar State
    var avatarPath by remember { mutableStateOf(getAvatarPath(context)) }
    var avatarVersion by remember { mutableIntStateOf(0) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val file = File(context.filesDir, "user_avatar.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                saveAvatarPath(context, file.absolutePath)
                avatarPath = file.absolutePath
                avatarVersion++
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Direct Delete Permission State
    var directDeleteEnabled by remember {
        mutableStateOf(MediaStorageHelper.hasSilentManageMediaAccess(context))
    }
    var showDirectDeleteDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                directDeleteEnabled = MediaStorageHelper.hasSilentManageMediaAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var activeInfoSheet by remember { mutableStateOf<InfoSheetType?>(null) }

    // Theme-adaptive colors
    val bgColor = if (dark) Color(0xFF0A0910) else Color(0xFFF7F5FB)
    val cardBg = if (dark) Color(0xFF161522).copy(alpha = 0.85f) else Color.White
    val cardBorder = if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFFE8E5F0)
    val textPrimary = if (dark) Color.White else Color(0xFF171622)
    val textSecondary = if (dark) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5B6B)
    val dividerColor = if (dark) Color.White.copy(alpha = 0.08f) else Color(0xFFE7E4F0)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(bottom = 104.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (dark) Color(0xFF2B2444) else Color(0xFFE7E1FB),
                    border = BorderStroke(1.dp, SettingsPurple.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = SettingsPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Profile Header: User Profile Picture & Renamable Name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clickable { galleryPickerLauncher.launch("image/*") }
                ) {
                    // Main Avatar Circle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(if (dark) Color(0xFF201C33) else Color(0xFFE8E3FA))
                            .border(2.5.dp, SettingsPurple, CircleShape)
                    ) {
                        val file = avatarPath?.let { File(it) }
                        if (file != null && file.exists()) {
                            val imageRequest = remember(file.absolutePath, avatarVersion) {
                                coil.request.ImageRequest.Builder(context)
                                    .data(file)
                                    .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                                    .diskCachePolicy(coil.request.CachePolicy.DISABLED)
                                    .crossfade(true)
                                    .build()
                            }
                            AsyncImage(
                                model = imageRequest,
                                contentDescription = "Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Default Profile Icon",
                                tint = SettingsPurple,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    // Camera Badge Overlay (Positioned outside Avatar clip so it never gets cut off!)
                    Surface(
                        shape = CircleShape,
                        color = SettingsPurple,
                        border = BorderStroke(2.dp, if (dark) Color(0xFF0A0910) else Color(0xFFF7F5FB)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Change Profile Picture",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            renameInputText = userName
                            showRenameDialog = true
                        }
                    ) {
                        Text(
                            text = userName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename User",
                            tint = SettingsPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (dark) Color(0xFF221D36) else Color(0xFFEBE6FC),
                        border = BorderStroke(1.dp, SettingsPurple.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = SettingsAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Gallery User",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Compact Stats Cards (Smaller Size for Photos, Videos, In Trash)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactStatItem(
                        icon = Icons.Default.Photo,
                        iconTint = SettingsPurple,
                        count = String.format("%,d", totalPhotosCount),
                        label = "Photos",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = onPhotosOnlyClick,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(dividerColor)
                    )

                    CompactStatItem(
                        icon = Icons.Default.PlayCircle,
                        iconTint = SettingsBlue,
                        count = String.format("%,d", totalVideosCount),
                        label = "Videos",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = onVideosOnlyClick,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(dividerColor)
                    )

                    CompactStatItem(
                        icon = Icons.Default.Delete,
                        iconTint = SettingsRed,
                        count = String.format("%,d", totalTrashCount),
                        label = "In Trash",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = onTrashClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // App Preferences Section
            Text(
                text = "App Preferences",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            // Requirement 4: Theme Button Matching Reference Img 1
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Soft Lavender Icon Box
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (dark) Color(0xFF28223B) else Color(0xFFEDE7F6))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = SettingsPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Dark Mode",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (dark) "Dark theme enabled" else "Light theme enabled",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }

                    Switch(
                        checked = dark,
                        onCheckedChange = { isDark ->
                            AppThemeController.setDarkTheme(context, isDark)
                            onToggleTheme()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SettingsPurple,
                            uncheckedThumbColor = Color(0xFF6B6578),
                            uncheckedTrackColor = if (dark) Color(0xFF332D48) else Color(0xFFE2DCF0)
                        )
                    )
                }
            }

            // Requirement 5: Direct Delete Card Matching Reference Img 2
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .then(
                        if (!directDeleteEnabled) {
                            Modifier.clickable { showDirectDeleteDialog = true }
                        } else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (dark) Color(0xFF28223B) else Color(0xFFEDE7F6))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = SettingsPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Direct Delete",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))

                        // Strictly Single Line Subtitle with Bold Green Enabled or Light Red Disabled
                        Text(
                            text = buildAnnotatedString {
                                append("Media Management • ")
                                if (directDeleteEnabled) {
                                    withStyle(SpanStyle(color = Color(0xFF10B981), fontWeight = FontWeight.Bold)) {
                                        append("Enabled")
                                    }
                                } else {
                                    withStyle(SpanStyle(color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)) {
                                        append("Disabled")
                                    }
                                }
                            },
                            fontSize = 12.sp,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }

                    if (!directDeleteEnabled) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Allow Permission",
                            tint = textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Private Vault Card
            SettingsActionCard(
                icon = Icons.Default.Lock,
                iconTint = SettingsBlue,
                title = "Private Vault",
                subtitle = "Keep your photos & videos secure",
                cardBg = cardBg,
                cardBorder = cardBorder,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = onVaultClick
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Information Section
            Text(
                text = "Information",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            SettingsActionCard(
                icon = Icons.Default.Shield,
                iconTint = SettingsAmber,
                title = "Privacy Policy",
                subtitle = "How we handle your data",
                cardBg = cardBg,
                cardBorder = cardBorder,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = { activeInfoSheet = InfoSheetType.PRIVACY_POLICY }
            )

            SettingsActionCard(
                icon = Icons.Default.Description,
                iconTint = SettingsIndigo,
                title = "Terms and Conditions",
                subtitle = "Rules and usage guidelines",
                cardBg = cardBg,
                cardBorder = cardBorder,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = { activeInfoSheet = InfoSheetType.TERMS }
            )

            SettingsActionCard(
                icon = Icons.Outlined.Info,
                iconTint = SettingsTeal,
                title = "About",
                subtitle = "App version, credits and more",
                cardBg = cardBg,
                cardBorder = cardBorder,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = { activeInfoSheet = InfoSheetType.ABOUT }
            )
        }

        // Rename User Dialog
        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text("Edit Display Name", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Enter your custom display name:", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = renameInputText,
                            onValueChange = { renameInputText = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (renameInputText.isNotBlank()) {
                                saveUserName(context, renameInputText.trim())
                                userName = renameInputText.trim()
                            }
                            showRenameDialog = false
                        }
                    ) {
                        Text("Save", color = SettingsPurple, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Direct Delete Permission Dialog Box
        if (showDirectDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDirectDeleteDialog = false },
                title = { Text("Enable Direct Delete Access", fontWeight = FontWeight.Bold) },
                text = {
                    Text("Granting Media Management permission allows Picnexa to delete or trash items directly without triggering system confirmation popups every time.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDirectDeleteDialog = false
                            MediaStorageHelper.openInstantDeletePermissionSettings(context)
                        }
                    ) {
                        Text("Open Settings", color = SettingsPurple, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDirectDeleteDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Requirement 6: Info Content Bottom Sheet with SOLID OPAQUE Container Color (No text bleed-through)
        activeInfoSheet?.let { sheetType ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { activeInfoSheet = null },
                sheetState = sheetState,
                containerColor = if (dark) Color(0xFF1C1A29) else Color(0xFFFAF8F2), // Solid opaque background
                scrimColor = Color.Black.copy(alpha = 0.65f),
                contentColor = textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = sheetType.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = SettingsPurple
                    )
                    HorizontalDivider(color = dividerColor)
                    when (sheetType) {
                        InfoSheetType.PRIVACY_POLICY -> {
                            InfoParagraph(
                                heading = "100% On-Device & Offline",
                                body = "Picnexa processes and displays your photos, videos, favorites, profile avatar, and Trash items strictly on your local device. No media or personal metadata is ever uploaded to external servers.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                            InfoParagraph(
                                heading = "No Tracking or Accounts",
                                body = "Picnexa does not require sign-in, does not collect analytics, and does not share your library with third parties.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                            InfoParagraph(
                                heading = "Permissions",
                                body = "Media storage permission is used solely to read and organize photos and videos stored on your device.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }

                        InfoSheetType.TERMS -> {
                            InfoParagraph(
                                heading = "Personal Use License",
                                body = "Picnexa is provided for personal, non-commercial photo and video management on your Android device.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                            InfoParagraph(
                                heading = "Trash & Permanent Deletion",
                                body = "Items moved to Trash remain recoverable for 30 days unless you choose Delete Permanently or Empty Trash. Permanently deleted items cannot be recovered by Picnexa.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                            InfoParagraph(
                                heading = "User Responsibility",
                                body = "You retain full ownership and responsibility for all media stored and managed through the app.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }

                        InfoSheetType.ABOUT -> {
                            InfoParagraph(
                                heading = "Picnexa Gallery • v1.0.0",
                                body = "A clean, fast, privacy-focused offline photo & video gallery built with Jetpack Compose and Material 3.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                            InfoParagraph(
                                heading = "Key Features",
                                body = "Full-screen gesture viewer with pinch-to-zoom and swipe-down to Trash, Private Vault, smart local albums, and 30-day Trash recovery.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                            InfoParagraph(
                                heading = "Credits",
                                body = "Designed and crafted with care for effortless, private mobile photography.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatItem(
    icon: ImageVector,
    iconTint: Color,
    count: String,
    label: String,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = count,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = textSecondary
        )
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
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

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InfoParagraph(
    heading: String,
    body: String,
    textPrimary: Color,
    textSecondary: Color
) {
    Column {
        Text(
            text = heading,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = body,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = textSecondary
        )
    }
}
