package com.geektimer.app.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/** Четыре разрешения, без которых сессия работает не полностью. */
enum class PermissionKind { NOTIFICATIONS, USAGE_ACCESS, OVERLAY, BATTERY }

/** «Контрольный список»: проверить разрешение и открыть нужную страницу настроек. */
object Permissions {

    fun isGranted(context: Context, kind: PermissionKind): Boolean = when (kind) {
        PermissionKind.NOTIFICATIONS -> NotificationManagerCompat.from(context).areNotificationsEnabled()
        PermissionKind.USAGE_ACCESS -> hasUsageAccess(context)
        PermissionKind.OVERLAY -> Settings.canDrawOverlays(context)
        PermissionKind.BATTERY ->
            context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    fun snapshot(context: Context): Map<PermissionKind, Boolean> =
        PermissionKind.entries.associateWith { isGranted(context, it) }

    /** Открыть страницу настроек. Если на этом телефоне её нет — карточку приложения. */
    fun open(context: Context, kind: PermissionKind) {
        try {
            context.startActivity(settingsIntent(context, kind).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            openAppDetails(context)
        } catch (e: SecurityException) {
            openAppDetails(context)
        }
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Xiaomi, Redmi и POCO сами закрывают фоновые приложения — им нужна отдельная подсказка. */
    val isXiaomiFamily: Boolean
        get() = listOf(Build.MANUFACTURER, Build.BRAND).any { name ->
            XIAOMI_NAMES.any { it.equals(name, ignoreCase = true) }
        }

    /** Пробует открыть экран автозапуска MIUI/HyperOS. Возвращает false, если не вышло. */
    fun openXiaomiAutostart(context: Context): Boolean = try {
        val intent = Intent()
            .setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    @SuppressLint("BatteryLife")
    private fun settingsIntent(context: Context, kind: PermissionKind): Intent {
        val packageUri = Uri.parse("package:${context.packageName}")
        return when (kind) {
            PermissionKind.NOTIFICATIONS ->
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            PermissionKind.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            PermissionKind.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)
            PermissionKind.BATTERY -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri)
        }
    }

    private fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    private val XIAOMI_NAMES = listOf("xiaomi", "redmi", "poco")
}
