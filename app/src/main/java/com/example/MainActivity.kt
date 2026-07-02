package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Web
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.NotificationHistoryScreen
import com.example.ui.screens.SimulatorSettingsScreen
import com.example.ui.screens.WebPortalScreen
import com.example.ui.theme.MyApplicationTheme

enum class AppTab {
    WEB,
    NOTIFICATIONS,
    SIMULATOR
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppContainer()
            }
        }
    }
}

@Composable
fun MainAppContainer() {
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel()
    
    // State collection
    val isConnected by viewModel.isConnected.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val webUrl by viewModel.webUrl.collectAsState()
    
    var currentTab by remember { mutableStateOf(AppTab.WEB) }
    var hasNotificationPermission by remember { mutableStateOf(false) }

    // Request permissions launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            Toast.makeText(context, "เปิดระบบแจ้งเตือนสำเร็จ!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "การแจ้งเตือนจะไม่แสดงในขณะที่แอปย่ออยู่เนื่องจากไม่ได้รับอนุญาต", Toast.LENGTH_LONG).show()
        }
    }

    // Auto-request notifications permission on Android 13+ when app opens
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                hasNotificationPermission = true
            } else {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hasNotificationPermission = true
        }
    }

    // Main Scaffold with adaptive safe areas
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                modifier = Modifier.testTag("app_navigation_bar")
            ) {
                // Web Portal Tab
                NavigationBarItem(
                    selected = currentTab == AppTab.WEB,
                    onClick = { currentTab = AppTab.WEB },
                    label = { Text("Web Portal", fontSize = 11.sp) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.WEB) Icons.Filled.Web else Icons.Outlined.Web,
                            contentDescription = "Web Portal"
                        )
                    },
                    modifier = Modifier.testTag("tab_web")
                )

                // Notifications History Tab
                val unreadCount = notifications.count { !it.isRead }
                NavigationBarItem(
                    selected = currentTab == AppTab.NOTIFICATIONS,
                    onClick = {
                        currentTab = AppTab.NOTIFICATIONS
                        // Mark all as read when navigating to notifications page
                        notifications.forEach {
                            if (!it.isRead) viewModel.markAsRead(it.id)
                        }
                    },
                    label = { Text("แจ้งเตือน", fontSize = 11.sp) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge {
                                        Text(
                                            text = unreadCount.toString(),
                                            modifier = Modifier.testTag("unread_badge_count")
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (currentTab == AppTab.NOTIFICATIONS) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsActive,
                                contentDescription = "แจ้งเตือน",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    modifier = Modifier.testTag("tab_notifications")
                )

                // Simulator & Settings Tab
                NavigationBarItem(
                    selected = currentTab == AppTab.SIMULATOR,
                    onClick = { currentTab = AppTab.SIMULATOR },
                    label = { Text("จำลอง & คู่มือ", fontSize = 11.sp) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.SIMULATOR) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = "จำลอง & ตั้งค่า"
                        )
                    },
                    modifier = Modifier.testTag("tab_simulator")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.WEB -> {
                    WebPortalScreen(
                        url = webUrl,
                        isConnected = isConnected,
                        onUrlChanged = { viewModel.updateWebUrl(it) }
                    )
                }
                AppTab.NOTIFICATIONS -> {
                    NotificationHistoryScreen(
                        notifications = notifications,
                        onDelete = { viewModel.deleteNotification(it) },
                        onClearAll = { viewModel.clearAllNotifications() }
                    )
                }
                AppTab.SIMULATOR -> {
                    SimulatorSettingsScreen(
                        onTriggerInstant = { t, b, type ->
                            viewModel.triggerInstantNotification(t, b, type)
                        },
                        onTriggerDelayed = { t, b, s, type ->
                            viewModel.triggerDelayedNotification(t, b, s, type)
                        }
                    )
                }
            }
        }
    }
}
