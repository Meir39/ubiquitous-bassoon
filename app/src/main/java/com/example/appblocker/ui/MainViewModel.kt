package com.example.appblocker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appblocker.data.AppInfo
import com.example.appblocker.data.AppRepository
import com.example.appblocker.data.BlockedApp
import com.example.appblocker.data.AppBlockerApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

class MainViewModel(private val repository: AppRepository) : ViewModel() {

    // 所有已安装应用
    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps = _installedApps

    // 被限制的应用
    private val _blockedApps = MutableStateFlow<List<BlockedApp>>(emptyList())
    val blockedApps = _blockedApps

    // 合并：已安装应用 + 限制状态
    val appsWithBlockStatus = combine(installedApps, blockedApps) { installed, blocked ->
        val blockedMap = blocked.associateBy { it.packageName }
        installed.map { app ->
            AppWithBlockStatus(
                appInfo = app,
                blockedApp = blockedMap[app.packageName]
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    // 添加限制弹窗状态
    var selectedAppForBlock: AppInfo? = null
        private set

    var blockDurationMinutes = 30

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _installedApps.value = repository.getInstalledApps()
        }
        
        viewModelScope.launch {
            repository.getBlockedAppsFlow().collect { blocked ->
                _blockedApps.value = blocked
            }
        }
    }

    fun onAppClick(app: AppWithBlockStatus) {
        if (app.blockedApp != null) {
            // 已被限制，可以点击查看详情或移除
            // 这里简单处理：不做额外操作，UI层处理长按移除
        } else {
            // 未被限制，打开设置限制弹窗
            selectedAppForBlock = app.appInfo
            blockDurationMinutes = 30 // 默认30分钟
        }
    }

    fun confirmBlock() {
        selectedAppForBlock?.let { app ->
            viewModelScope.launch {
                repository.setBlockedApp(app.packageName, app.appName, blockDurationMinutes)
            }
            selectedAppForBlock = null
        }
    }

    fun cancelBlock() {
        selectedAppForBlock = null
    }

    fun removeBlock(packageName: String) {
        viewModelScope.launch {
            repository.removeBlockedApp(packageName)
        }
    }

    fun toggleBlock(packageName: String, isActive: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockedApp(packageName, isActive)
        }
    }

    // 权限检查
    fun isAccessibilityServiceEnabled(): Boolean {
        return com.example.appblocker.service.AppMonitorService.isServiceEnabled(
            AppBlockerApplication.getInstance()
        )
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = AppBlockerApplication.getInstance().getSystemService(android.app.AppOpsManager::class.java)
        val mode = appOps.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            AppBlockerApplication.getInstance().packageName
        )
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }
}

data class AppWithBlockStatus(
    val appInfo: AppInfo,
    val blockedApp: BlockedApp?
)