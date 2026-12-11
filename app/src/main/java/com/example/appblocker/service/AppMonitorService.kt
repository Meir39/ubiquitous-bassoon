package com.example.appblocker.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.appblocker.data.AppBlockerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppMonitorService : AccessibilityService() {

    private val TAG = "AppMonitorService"
    private var lastForegroundPackage: String? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event?.let {
            when (event.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                    val packageName = event.packageName?.toString()
                    if (packageName != null && packageName != lastForegroundPackage) {
                        lastForegroundPackage = packageName
                        checkAndBlockApp(packageName)
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Accessibility service connected")
        
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            notificationTimeout = 100
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                this.packageNames = null // 监听所有包
            }
        }
        setServiceInfo(info)
    }

    private fun checkAndBlockApp(packageName: String) {
        // 不拦截自己、系统关键应用、桌面
        if (isSystemCriticalApp(packageName)) return
        
        scope.launch {
            val dao = AppBlockerApplication.getInstance().blockedAppDao
            val blockedApp = dao.getActiveBlockedApp(packageName)
            
            blockedApp?.let { app ->
                if (app.isInBlockPeriod()) {
                    // 在限制期内，强制返回桌面
                    blockApp(packageName)
                    // 更新最后拦截时间
                    dao.update(app.copy(lastBlockedAt = System.currentTimeMillis()))
                }
            }
        }
    }

    private fun isSystemCriticalApp(packageName: String): Boolean {
        val criticalPackages = setOf(
            "com.android.systemui",
            "android",
            "com.android.settings",
            "com.android.keyguard",
            "com.android.phone",
            packageName // 自己
        )
        return packageName in criticalPackages || packageName.startsWith("com.android.") && packageName.contains("launcher")
    }

    private fun blockApp(packageName: String) {
        // 发送HOME键返回桌面
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        
        // 也可以尝试通过AccessibilityAction强制返回
        performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        
        Log.i(TAG, "Blocked app: $packageName")
    }

    companion object {
        fun isServiceEnabled(context: android.content.Context): Boolean {
            val enabledServices = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: ""
            return enabledServices.contains("com.example.appblocker.service.AppMonitorService")
        }
    }
}