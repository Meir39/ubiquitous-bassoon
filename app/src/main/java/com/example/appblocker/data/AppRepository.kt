package com.example.appblocker.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val blockedAppDao: BlockedAppDao = AppBlockerApplication.getInstance().blockedAppDao

    // 获取所有已安装的启动器应用
    fun getInstalledApps(): List<AppInfo> {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
        intent.addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val resolveInfos = packageManager.queryIntentActivities(intent, 0)
        
        val apps = mutableListOf<AppInfo>()
        val seenPackages = mutableSetOf<String>()
        
        for (resolveInfo in resolveInfos) {
            val packageName = resolveInfo.activityInfo.packageName
            if (packageName !in seenPackages) {
                seenPackages.add(packageName)
                try {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    apps.add(AppInfo.fromApplicationInfo(appInfo, packageManager))
                } catch (e: PackageManager.NameNotFoundException) {
                    // 忽略
                }
            }
        }
        
        return apps.sortedBy { it.appName.lowercase() }
    }

    // 获取被限制的应用列表 (Flow)
    fun getBlockedAppsFlow(): Flow<List<BlockedApp>> = blockedAppDao.getActiveBlockedApps()

    // 获取所有被限制的应用 (包含非激活)
    fun getAllBlockedAppsFlow(): Flow<List<BlockedApp>> = blockedAppDao.getAllBlockedApps()

    // 添加/更新限制
    suspend fun setBlockedApp(packageName: String, appName: String, durationMinutes: Int) {
        val blockedApp = BlockedApp(
            packageName = packageName,
            appName = appName,
            blockDurationMinutes = durationMinutes,
            isActive = true,
            lastBlockedAt = System.currentTimeMillis()
        )
        blockedAppDao.insert(blockedApp)
    }

    // 移除限制
    suspend fun removeBlockedApp(packageName: String) {
        blockedAppDao.delete(packageName)
    }

    // 切换激活状态
    suspend fun toggleBlockedApp(packageName: String, isActive: Boolean) {
        blockedAppDao.getByPackageName(packageName)?.let { app ->
            blockedAppDao.update(app.copy(isActive = isActive))
        }
    }

    // 检查应用是否被限制且在限制期内
    suspend fun isAppBlocked(packageName: String): Boolean {
        val blockedApp = blockedAppDao.getActiveBlockedApp(packageName)
        return blockedApp?.isInBlockPeriod() == true
    }

    // 记录拦截时间
    suspend fun recordBlockTime(packageName: String) {
        blockedAppDao.getByPackageName(packageName)?.let { app ->
            blockedAppDao.update(app.copy(lastBlockedAt = System.currentTimeMillis()))
        }
    }

    // 获取剩余限制时间
    suspend fun getRemainingBlockMinutes(packageName: String): Long {
        return blockedAppDao.getByPackageName(packageName)?.remainingBlockMinutes() ?: 0
    }
}