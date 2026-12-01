package com.geektimer.app.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.telecom.TelecomManager

/** Приложение, которое можно разрешить в настройках. */
data class InstalledApp(val packageName: String, val label: String)

/**
 * Белый список. Всегда пропускаем: себя, звонилку, рабочий стол, системный интерфейс,
 * настройки и экраны разрешений. Остальное — по выбору студента.
 */
class Whitelist(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    private val always: Set<String> by lazy {
        buildSet {
            add(context.packageName)
            addAll(SYSTEM_PACKAGES)
            context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let(::add)
            addAll(packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)))
            addAll(packagesFor(Intent(Intent.ACTION_DIAL)))
        }
    }

    fun isAllowed(packageName: String, userAllowed: Set<String>): Boolean =
        packageName in always || packageName in userAllowed

    /** Человеческое название приложения; если не нашли — имя пакета. */
    fun label(packageName: String): String = runCatching {
        pm.getApplicationLabel(appInfo(packageName)).toString()
    }.getOrDefault(packageName)

    /** Приложения с иконкой на рабочем столе, которые студент может разрешить. По алфавиту. */
    fun selectableApps(): List<InstalledApp> =
        resolve(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER))
            .map { it.activityInfo.packageName }
            .distinct()
            .filterNot { it in always }
            .map { InstalledApp(it, label(it)) }
            .sortedBy { it.label.lowercase() }

    private fun packagesFor(intent: Intent): List<String> = resolve(intent).map { it.activityInfo.packageName }

    private fun resolve(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    private fun appInfo(packageName: String): ApplicationInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }

    private companion object {
        val SYSTEM_PACKAGES = listOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.emergency",
            "com.miui.securitycenter",
        )
    }
}
