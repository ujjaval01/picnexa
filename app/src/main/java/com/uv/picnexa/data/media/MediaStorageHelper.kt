package com.uv.picnexa.data.media

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.uv.picnexa.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Handles real on-device MediaStore Trash, Restore, and Permanent Delete operations
 * across Android 8–15+ (including Scoped Storage PendingIntent confirmations).
 */
object MediaStorageHelper {

    fun hasSilentManageMediaAccess(context: Context): Boolean {
        val manageMedia = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaStore.canManageMedia(context)
        } else {
            false
        }
        val manageAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            false
        }
        return manageMedia || manageAllFiles
    }

    private val redirectScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var redirectWatcherJob: Job? = null

    fun openInstantDeletePermissionSettings(context: Context) {
        val appContext = context.applicationContext
        val packageUri = Uri.parse("package:${appContext.packageName}")
        val intent = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, packageUri)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri)
            }
            else -> {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            appContext.startActivity(intent)
        } catch (_: Exception) {
            appContext.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }

        // Automatically bring Picnexa back to the foreground the moment the user toggles Allow
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasSilentManageMediaAccess(appContext)) {
            redirectWatcherJob?.cancel()
            redirectWatcherJob = redirectScope.launch {
                val maxAttempts = 240 // up to 60 seconds
                repeat(maxAttempts) {
                    delay(250)
                    if (hasSilentManageMediaAccess(appContext)) {
                        withContext(Dispatchers.Main) {
                            val returnIntent = Intent(appContext, MainActivity::class.java).apply {
                                addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                                )
                            }
                            appContext.startActivity(returnIntent)
                        }
                        return@launch
                    }
                }
            }
        }
    }

    /**
     * Moves [uris] to/from Android's real MediaStore Trash.
     * Returns `true` if completed silently immediately, or `false` if a system confirmation dialog
     * was launched via [intentSenderLauncher] (in which case the caller's result callback finalizes).
     */
    suspend fun trashOrRestoreMedia(
        context: Context,
        uris: List<Uri>,
        moveToTrash: Boolean,
        intentSenderLauncher: ActivityResultLauncher<IntentSenderRequest>?
    ): Boolean = withContext(Dispatchers.IO) {
        val contentUris = uris.filter { it.scheme == "content" }
        if (contentUris.isEmpty()) return@withContext true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Try silent update if app has MANAGE_MEDIA or MANAGE_EXTERNAL_STORAGE
            if (hasSilentManageMediaAccess(context)) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_TRASHED, if (moveToTrash) 1 else 0)
                }
                var allSucceeded = true
                for (uri in contentUris) {
                    try {
                        val updated = context.contentResolver.update(uri, values, null, null)
                        if (updated <= 0) allSucceeded = false
                    } catch (_: SecurityException) {
                        allSucceeded = false
                    }
                }
                if (allSucceeded) return@withContext true
            }

            // Standard Android 11+ system Trash request
            if (intentSenderLauncher != null) {
                val pendingIntent = MediaStore.createTrashRequest(
                    context.contentResolver,
                    contentUris,
                    moveToTrash
                )
                withContext(Dispatchers.Main) {
                    intentSenderLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                }
                return@withContext false
            }
            return@withContext false
        } else {
            // Android 10 and below: no system trash bin, only permanent delete if moveToTrash = true
            if (!moveToTrash) return@withContext true
            return@withContext deleteMediaLegacy(context, contentUris, intentSenderLauncher)
        }
    }

    /**
     * Permanently deletes [uris] from device storage.
     * Returns `true` if completed silently immediately, or `false` if a system confirmation dialog
     * was launched via [intentSenderLauncher].
     */
    suspend fun permanentlyDeleteMedia(
        context: Context,
        uris: List<Uri>,
        intentSenderLauncher: ActivityResultLauncher<IntentSenderRequest>?
    ): Boolean = withContext(Dispatchers.IO) {
        val contentUris = uris.filter { it.scheme == "content" }
        if (contentUris.isEmpty()) return@withContext true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (hasSilentManageMediaAccess(context)) {
                var allDeleted = true
                for (uri in contentUris) {
                    try {
                        val deleted = context.contentResolver.delete(uri, null, null)
                        if (deleted <= 0) allDeleted = false
                    } catch (_: SecurityException) {
                        allDeleted = false
                    }
                }
                if (allDeleted) return@withContext true
            }

            if (intentSenderLauncher != null) {
                val pendingIntent = MediaStore.createDeleteRequest(
                    context.contentResolver,
                    contentUris
                )
                withContext(Dispatchers.Main) {
                    intentSenderLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                }
                return@withContext false
            }
            return@withContext false
        } else {
            return@withContext deleteMediaLegacy(context, contentUris, intentSenderLauncher)
        }
    }

    private suspend fun deleteMediaLegacy(
        context: Context,
        contentUris: List<Uri>,
        intentSenderLauncher: ActivityResultLauncher<IntentSenderRequest>?
    ): Boolean {
        for (uri in contentUris) {
            try {
                context.contentResolver.delete(uri, null, null)
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                    if (intentSenderLauncher != null) {
                        withContext(Dispatchers.Main) {
                            intentSenderLauncher.launch(
                                IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build()
                            )
                        }
                        return false
                    }
                }
                return false
            }
        }
        return true
    }

    fun isResultOk(resultCode: Int): Boolean = resultCode == Activity.RESULT_OK
}
