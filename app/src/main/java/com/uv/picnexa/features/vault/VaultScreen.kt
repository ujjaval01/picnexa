package com.uv.picnexa.features.vault

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun VaultScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val palette = rememberVaultPalette()

    val settingsLoaded by viewModel.settingsLoaded.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val showRecoveryFlow by viewModel.showRecoveryFlow.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    // FLAG_SECURE temporarily disabled to allow screenshots for store listing
    /*
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        val hadFlagSecure = window?.let {
            (it.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        } ?: false
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadFlagSecure) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
    */

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BackHandler {
        when {
            !settingsLoaded -> onClose()
            showRecoveryFlow -> viewModel.setRecoveryFlowVisible(false)
            !isUnlocked -> onClose()
            else -> {
                if (!viewModel.navigateBackInsideVault()) {
                    onClose()
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        when {
            !settingsLoaded -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }

            !settings.isVaultInitialized -> {
                VaultSetupScreen(
                    viewModel = viewModel,
                    onBack = onClose
                )
            }

            showRecoveryFlow -> {
                VaultRecoveryScreen(
                    viewModel = viewModel,
                    onBack = { viewModel.setRecoveryFlowVisible(false) }
                )
            }

            !isUnlocked -> {
                VaultUnlockScreen(
                    viewModel = viewModel,
                    onBack = onClose,
                    onOpenRecovery = { viewModel.setRecoveryFlowVisible(true) }
                )
            }

            else -> {
                when (currentSubScreen) {
                    VaultSubScreen.HOME -> {
                        VaultHomeScreen(
                            viewModel = viewModel,
                            onCloseVault = onClose
                        )
                    }
                    VaultSubScreen.FOLDER_DETAIL -> {
                        VaultFolderScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBackInsideVault() }
                        )
                    }
                    VaultSubScreen.IMPORT -> {
                        VaultImportScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBackInsideVault() }
                        )
                    }
                    VaultSubScreen.VIEWER -> {
                        VaultMediaViewerScreen(
                            viewModel = viewModel,
                            onClose = { viewModel.navigateBackInsideVault() }
                        )
                    }
                    VaultSubScreen.SETTINGS -> {
                        VaultSettingsScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBackInsideVault() }
                        )
                    }
                    VaultSubScreen.SECURITY_ACCESS -> {
                        VaultSecurityAccessScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBackInsideVault() }
                        )
                    }
                    VaultSubScreen.AUTO_LOCK -> {
                        VaultAutoLockScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBackInsideVault() }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}
