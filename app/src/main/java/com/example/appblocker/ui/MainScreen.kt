package com.example.appblocker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.appblocker.R
import com.example.appblocker.data.AppInfo
import com.example.appblocker.data.BlockedApp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageStatsSettings: () -> Unit
) {
    val appsWithStatus by viewModel.appsWithBlockStatus.collectAsStateWithLifecycle()
    val showBlockDialog by remember { mutableStateOf(false) }
    val selectedApp = viewModel.selectedAppForBlock
    var blockDuration by remember { mutableStateOf(viewModel.blockDurationMinutes) }

    // 权限检查
    val accessibilityEnabled = remember { mutableStateOf(viewModel.isAccessibilityServiceEnabled()) }
    val usageStatsEnabled = remember { mutableStateOf(viewModel.hasUsageStatsPermission()) }

    // 如果权限未开启，显示引导
    if (!accessibilityEnabled.value || !usageStatsEnabled.value) {
        PermissionGuideScreen(
            accessibilityEnabled = accessibilityEnabled.value,
            usageStatsEnabled = usageStatsEnabled.value,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onOpenUsageStatsSettings = onOpenUsageStatsSettings,
            onRetry = {
                accessibilityEnabled.value = viewModel.isAccessibilityServiceEnabled()
                usageStatsEnabled.value = viewModel.hasUsageStatsPermission()
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // 已限制应用列表
            if (appsWithStatus.filter { it.blockedApp != null }.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.blocked_apps_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
                BlockedAppsList(
                    apps = appsWithStatus.filter { it.blockedApp != null },
                    onRemove = { packageName -> viewModel.removeBlock(packageName) },
                    onToggle = { packageName, isActive -> viewModel.toggleBlock(packageName, isActive) }
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))
            }

            // 所有应用列表
            Text(
                text = stringResource(R.string.app_list_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
            
            AppList(
                apps = appsWithStatus.filter { it.blockedApp == null },
                onAppClick = { app -> 
                    viewModel.onAppClick(app)
                    blockDuration = viewModel.blockDurationMinutes
                }
            )
        }
    }

    // 设置限制弹窗
    if (selectedApp != null) {
        BlockDurationDialog(
            appName = selectedApp.appName,
            durationMinutes = blockDuration,
            onDurationChange = { blockDuration = it },
            onConfirm = {
                viewModel.blockDurationMinutes = blockDuration
                viewModel.confirmBlock()
            },
            onDismiss = { viewModel.cancelBlock() }
        )
    }
}

@Composable
fun PermissionGuideScreen(
    accessibilityEnabled: Boolean,
    usageStatsEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageStatsSettings: () -> Unit,
    onRetry: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "请开启必要权限",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
            )

            PermissionItem(
                title = "无障碍服务",
                description = "用于监控前台应用切换，实现自动拦截",
                enabled = accessibilityEnabled,
                onClick = onOpenAccessibilitySettings
            )

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            PermissionItem(
                title = "应用使用统计",
                description = "用于获取应用使用情况",
                enabled = usageStatsEnabled,
                onClick = onOpenUsageStatsSettings
            )

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                Text("重新检查", fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun PermissionItem(
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
        )
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(text = description, fontSize = 12.sp, color = Color.Gray)
            }
            if (!enabled) {
                Button(onClick = onClick) {
                    Text("去开启", fontSize = 14.sp)
                }
            } else {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Filled.CheckCircle,
                    contentDescription = "已开启",
                    tint = Color.Green
                )
            }
        }
    }
}

@Composable
fun BlockedAppsList(
    apps: List<AppWithBlockStatus>,
    onRemove: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(apps) { item ->
            val blockedApp = item.blockedApp!!
            BlockedAppCard(
                appInfo = item.appInfo,
                blockedApp = blockedApp,
                onRemove = { onRemove(blockedApp.packageName) },
                onToggle = { onToggle(blockedApp.packageName, it) }
            )
        }
    }
}

@Composable
fun BlockedAppCard(
    appInfo: AppInfo,
    blockedApp: BlockedApp,
    onRemove: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val remainingMinutes = blockedApp.remainingBlockMinutes()
    val isActive = blockedApp.isActive
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
        )
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // App icon
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    appInfo.icon?.let { drawable ->
                        androidx.compose.ui.graphics.painter.Painter.fromDrawable(drawable)
                    } ?: painterResource(id = R.mipmap.ic_launcher)
                }

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(text = appInfo.appName, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (isActive) "剩余限制: ${remainingMinutes} 分钟" : "已暂停限制",
                        fontSize = 12.sp,
                        color = if (isActive) Color.Red else Color.Green
                    )
                }
            }

            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isActive,
                    onCheckedChange = onToggle
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Filled.Delete,
                        contentDescription = "移除限制",
                        tint = Color.Red
                    )
                }
            }
        }
    }
}

@Composable
fun AppList(
    apps: List<AppWithBlockStatus>,
    onAppClick: (AppWithBlockStatus) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(apps) { item ->
            AppItem(
                appInfo = item.appInfo,
                onClick = { onAppClick(item) }
            )
        }
    }
}

@Composable
fun AppItem(
    appInfo: AppInfo,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .wrapContentSize(),
        onClick = onClick
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                appInfo.icon?.let { drawable ->
                    androidx.compose.ui.graphics.painter.Painter.fromDrawable(drawable)
                } ?: painterResource(id = R.mipmap.ic_launcher)
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(text = appInfo.appName, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = appInfo.packageName,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

            Icon(
                imageVector = androidx.compose.material.icons.Icons.Filled.AddCircleOutline,
                contentDescription = "添加限制",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun BlockDurationDialog(
    appName: String,
    durationMinutes: Int,
    onDurationChange: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("限制 $appName") },
        text = {
            Column(
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            ) {
                Text("禁止使用时长: $durationMinutes 分钟", fontSize = 16.sp)
                Slider(
                    value = durationMinutes.toFloat(),
                    onValueChange = { onDurationChange(it.roundToInt()) },
                    valueRange = 1f..480f, // 1分钟到8小时
                    steps = (480 - 1),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
                Text("范围: 1分钟 - 8小时", fontSize = 12.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("确定")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}