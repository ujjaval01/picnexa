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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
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

    // Local profile avatar persisted in app-private storage
    var avatarFile by remember {
        mutableStateOf(loadSavedAvatarFile(context))
    }
    var avatarVersion by remember { mutableStateOf(0) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = saveAvatarLocally(context, uri)
            if (saved != null) {
                avatarFile = saved
                avatarVersion++
            }
        }
    }

    var showThemeMenu by remember { mutableStateOf(false) }
    var activeInfoSheet by remember { mutableStateOf<InfoSheetType?>(null) }

    // Theme-adaptive glassmorphic colors
    val bgColor = if (dark) Color(0xFF0A0910) else Color(0xFFF7F5FB)
    val cardBg = if (dark) Color(0xFF161522).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.68f)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f)
    val textPrimary = if (dark) Color.White else Color(0xFF171622)
    val textSecondary = if (dark) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5B6B)
    val dividerColor = if (dark) Color.White.copy(alpha = 0.08f) else Color(0xFFE7E4F0)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Atmospheric Mountain + Moon Header Backdrop
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
        ) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (dark) {
                        listOf(Color(0xFF1A1430), Color(0xFF121024), Color.Transparent)
                    } else {
                        listOf(Color(0xFFE3DCFA), Color(0xFFEEEBFA), Color.Transparent)
                    }
                )
            )

            // Soft Moon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (dark) {
                        listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.04f), Color.Transparent)
                    } else {
                        listOf(SettingsPurple.copy(alpha = 0.20f), Color.Transparent)
                    },
                    center = Offset(w * 0.78f, h * 0.42f),
                    radius = w * 0.16f
                ),
                center = Offset(w * 0.78f, h * 0.42f),
                radius = w * 0.16f
            )

            // Mountain Silhouette
            val mountainPath = Path().apply {
                moveTo(0f, h * 0.92f)
                lineTo(w * 0.28f, h * 0.74f)
                lineTo(w * 0.50f, h * 0.84f)
                lineTo(w * 0.72f, h * 0.62f)
                lineTo(w * 0.88f, h * 0.72f)
                lineTo(w, h * 0.64f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = mountainPath,
                brush = Brush.verticalGradient(
                    colors = if (dark) {
                        listOf(Color(0xFF282046).copy(alpha = 0.65f), Color.Transparent)
                    } else {
                        listOf(Color(0xFFCBBFF4).copy(alpha = 0.55f), Color.Transparent)
                    }
                )
            )
        }

        // Bottom subtle purple wave glow
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .align(Alignment.BottomCenter)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SettingsPurple.copy(alpha = if (dark) 0.22f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.9f),
                    radius = size.width * 0.75f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.9f),
                radius = size.width * 0.75f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(bottom = 104.dp)
        ) {
            // Top Bar: Back | Settings | Crown Badge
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

            // Profile Header: Tap Avatar to pick from Gallery | Name: User
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(if (dark) Color(0xFF201C33) else Color(0xFFE8E3FA))
                        .border(2.5.dp, SettingsPurple, CircleShape)
                        .clickable { galleryPickerLauncher.launch("image/*") }
                ) {
                    if (avatarFile != null && avatarFile!!.exists()) {
                        AsyncImage(
                            model = "${avatarFile!!.absolutePath}?v=$avatarVersion",
                            contentDescription = "Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Default Profile Icon",
                            tint = SettingsPurple,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(18.dp))

                Column {
                    Text(
                        text = "User",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (dark) Color(0xFF221D36) else Color(0xFFEBE6FC),
                        border = BorderStroke(1.dp, SettingsPurple.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = SettingsAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Gallery User",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your personal photo gallery",
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3-Column Stats Card: Photos | Videos | In Trash
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatColumnItem(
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
                            .height(44.dp)
                            .background(dividerColor)
                    )

                    StatColumnItem(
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
                            .height(44.dp)
                            .background(dividerColor)
                    )

                    StatColumnItem(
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

            Spacer(modifier = Modifier.height(22.dp))

            // App Preferences Section (Theme + Private Vault; Gesture Preferences removed)
            Text(
                text = "App Preferences",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )

            // Theme Card with Working Dark / Light Dropdown
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .clickable { showThemeMenu = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.Palette, tint = SettingsPurple)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                        Text(
                            text = "Choose your favorite look",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }

                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (dark) Color(0xFF28243E) else Color(0xFFECE8FA),
                            border = BorderStroke(1.dp, SettingsPurple.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { showThemeMenu = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (dark) "Dark" else "Light",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showThemeMenu,
                            onDismissRequest = { showThemeMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Dark") },
                                onClick = {
                                    showThemeMenu = false
                                    AppThemeController.setDarkTheme(context, true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Light") },
                                onClick = {
                                    showThemeMenu = false
                                    AppThemeController.setDarkTheme(context, false)
                                }
                            )
                        }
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

            // Direct Delete (No Popup) Permission Card on Android 11+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                var instantDeleteEnabled by remember {
                    mutableStateOf(MediaStorageHelper.hasSilentManageMediaAccess(context))
                }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            instantDeleteEnabled = MediaStorageHelper.hasSilentManageMediaAccess(context)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                SettingsActionCard(
                    icon = Icons.Default.Delete,
                    iconTint = SettingsRed,
                    title = "Direct Delete (No Popup)",
                    subtitle = if (instantDeleteEnabled) "Enabled • Photos trash without system dialog" else "Tap to allow Media Management access",
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = { MediaStorageHelper.openInstantDeletePermissionSettings(context) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Information Section
            Text(
                text = "Information",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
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

        // Info Content Bottom Sheet for Privacy Policy, Terms & Conditions, and About
        activeInfoSheet?.let { sheetType ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { activeInfoSheet = null },
                sheetState = sheetState,
                containerColor = cardBg,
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
                        fontSize = 19.sp,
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
private fun StatColumnItem(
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
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = count,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = textSecondary
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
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
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconBadge(icon = icon, tint = iconTint)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary
        )
        Text(
            text = body,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = textSecondary
        )
    }
}

private fun loadSavedAvatarFile(context: Context): File? {
    val file = File(context.filesDir, "profile_avatar.jpg")
    return if (file.exists() && file.length() > 0L) file else null
}

private fun saveAvatarLocally(context: Context, uri: Uri): File? {
    return try {
        val destFile = File(context.filesDir, "profile_avatar.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        if (destFile.exists() && destFile.length() > 0L) destFile else null
    } catch (_: Exception) {
        null
    }
}
