package com.example.util

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

sealed class ClipboardReadResult {
    data class Success(val text: String) : ClipboardReadResult()
    data object Empty : ClipboardReadResult()
    data object Unavailable : ClipboardReadResult()
}

object ClipboardHelper {
    fun readPrimaryText(context: Context): ClipboardReadResult {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return ClipboardReadResult.Unavailable
            if (!clipboard.hasPrimaryClip()) {
                return ClipboardReadResult.Empty
            }
            val clip = clipboard.primaryClip ?: return ClipboardReadResult.Empty
            if (clip.itemCount <= 0) return ClipboardReadResult.Empty
            val text = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (text.isBlank()) ClipboardReadResult.Empty else ClipboardReadResult.Success(text)
        } catch (_: SecurityException) {
            ClipboardReadResult.Unavailable
        } catch (_: Exception) {
            ClipboardReadResult.Unavailable
        }
    }

    fun copyText(context: Context, text: String, label: String = "Smart Flirt AI Reply"): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            val clip = ClipData.newPlainText(label, text)
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Exception) {
            false
        }
    }
}

object PermissionHelper {
    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildOverlayPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildAppSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
