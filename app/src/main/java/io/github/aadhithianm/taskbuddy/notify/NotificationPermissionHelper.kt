package io.github.aadhithianm.taskbuddy.notify

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationPermissionHelper {
    fun isPermissionRequired(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (isPermissionRequired()) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun shouldShowContextualPrompt(
        context: Context,
        remindersEnabled: Boolean,
        hasCreatedReminder: Boolean,
    ): Boolean = isPermissionRequired() &&
        remindersEnabled &&
        hasCreatedReminder &&
        !hasNotificationPermission(context)
}
