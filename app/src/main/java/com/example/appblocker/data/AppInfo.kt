package com.example.appblocker.data

import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import kotlinx.serialization.Serializable

@Serializable
data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val isSystemApp: Boolean = false
) {
    companion object {
        fun fromApplicationInfo(info: ApplicationInfo, packageManager: android.content.pm.PackageManager): AppInfo {
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            return AppInfo(
                packageName = info.packageName,
                appName = info.loadLabel(packageManager).toString(),
                icon = info.loadIcon(packageManager),
                isSystemApp = isSystem
            )
        }
    }
}