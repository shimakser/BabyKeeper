package by.shimakser.babykeeper.alarm

import android.app.Activity
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

internal fun Activity.ensureExactAlarmAccess() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val alarmManager = getSystemService(AlarmManager::class.java) ?: return
    if (alarmManager.canScheduleExactAlarms()) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:$packageName")
    }
    startActivity(intent)
}

internal fun Activity.ensureFullScreenIntentAccess() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    val manager = getSystemService(android.app.NotificationManager::class.java) ?: return
    if (manager.canUseFullScreenIntent()) return
    val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
        data = Uri.parse("package:$packageName")
    }
    startActivity(intent)
}
