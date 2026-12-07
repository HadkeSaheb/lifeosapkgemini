package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CustomNotificationItem
import com.example.data.model.GitHubSyncConfig
import com.example.data.model.SyncStatus
import com.example.notifications.NotificationHelper
import com.example.ui.navigation.LifeSection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors

@Composable
fun SettingsDialog(
    isDarkTheme: Boolean,
    isAppLockEnabled: Boolean,
    githubConfig: GitHubSyncConfig,
    syncStatus: SyncStatus,
    syncMessage: String,
    onToggleTheme: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onUpdateGitHubConfig: (GitHubSyncConfig) -> Unit,
    onPushAllToGitHub: ((Result<String>) -> Unit) -> Unit,
    onClearAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLifeOsColors.current
    var token by remember(githubConfig) { mutableStateOf(githubConfig.token) }
    var owner by remember(githubConfig) { mutableStateOf(githubConfig.owner) }
    var repo by remember(githubConfig) { mutableStateOf(githubConfig.repo) }
    var branch by remember(githubConfig) { mutableStateOf(githubConfig.branch.ifBlank { "main" }) }
    var autoSync by remember(githubConfig) { mutableStateOf(githubConfig.autoSyncEnabled) }
    var pushFeedback by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 560.dp).heightIn(max = 720.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(
                modifier = Modifier.padding(22.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Settings & Sync", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_settings_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close settings", tint = colors.sub)
                    }
                }

                // Theme Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.paper,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = colors.goldInk
                            )
                            Column {
                                Text("Appearance Theme", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Text(if (isDarkTheme) "Obsidian Dark Studio" else "Warm Paper Light", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                            }
                        }
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = { onToggleTheme() },
                            modifier = Modifier.testTag("settings_theme_switch")
                        )
                    }
                }

                // App Lock Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.paper,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = LifeOsPalette.Emerald)
                                Column {
                                    Text("Archive Lock Gate", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                    Text("Require PIN on launch", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                                }
                            }
                            Switch(
                                checked = isAppLockEnabled,
                                onCheckedChange = onToggleAppLock,
                                modifier = Modifier.testTag("settings_applock_switch")
                            )
                        }
                        if (isAppLockEnabled) {
                            OutlinedButton(
                                onClick = onLockNow,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_lock_now_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Lock Archive Now")
                            }
                        }
                    }
                }

                // GitHub Auto-Push Sync
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.paper,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = LifeOsPalette.Sky)
                            Text("GitHub Auto-Push Sync", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        }
                        Text(
                            "$syncStatus · $syncMessage",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.sub
                        )
                        OutlinedTextField(
                            value = owner,
                            onValueChange = { owner = it },
                            label = { Text("GitHub Username / Owner") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = repo,
                            onValueChange = { repo = it },
                            label = { Text("Repository Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = branch,
                            onValueChange = { branch = it },
                            label = { Text("Branch") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it },
                            label = { Text("Personal Access Token (Contents R/W)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-sync edits to GitHub", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateGitHubConfig(GitHubSyncConfig(token.trim(), owner.trim(), repo.trim(), branch.trim().ifBlank { "main" }, autoSync))
                                    pushFeedback = "GitHub sync settings saved"
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_github_config_button")
                            ) {
                                Text("Save Config")
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateGitHubConfig(GitHubSyncConfig(token.trim(), owner.trim(), repo.trim(), branch.trim().ifBlank { "main" }, autoSync))
                                    onPushAllToGitHub { res ->
                                        pushFeedback = res.getOrElse { it.message ?: "Push failed" }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("push_github_now_button")
                            ) {
                                Text("Push Snapshot")
                            }
                        }
                        if (pushFeedback != null) {
                            Text(pushFeedback!!, style = MaterialTheme.typography.labelMedium, color = LifeOsPalette.Emerald)
                        }
                    }
                }

                // Clear Local Storage
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LifeOsPalette.Rose.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, LifeOsPalette.Rose.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Local Archive Reset", style = MaterialTheme.typography.titleMedium, color = LifeOsPalette.Rose)
                        Text(
                            "Clears device modifications and restores bundled baseline JSON files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.sub
                        )
                        if (!confirmClear) {
                            OutlinedButton(
                                onClick = { confirmClear = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clear_storage_prompt_button"),
                                border = BorderStroke(1.dp, LifeOsPalette.Rose),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LifeOsPalette.Rose)
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Reset Local Overrides")
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { confirmClear = false },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        onClearAllData()
                                        confirmClear = false
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("confirm_clear_storage_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = LifeOsPalette.Rose, contentColor = Color.White)
                                ) { Text("Confirm Reset") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomNotificationsDialog(
    notifications: List<CustomNotificationItem>,
    onSaveList: (List<CustomNotificationItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    var showCreateForm by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var formTitle by remember { mutableStateOf("") }
    var formMsg by remember { mutableStateOf("") }
    var formType by remember { mutableStateOf("time") }
    var formTime by remember { mutableStateOf("09:00") }
    var formStartTime by remember { mutableStateOf("08:00") }
    var formEndTime by remember { mutableStateOf("21:00") }
    var formInterval by remember { mutableStateOf("30") }
    var formFreq by remember { mutableStateOf("daily") }
    var formTarget by remember { mutableStateOf("dashboard") }
    var toastInfo by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).widthIn(max = 600.dp).heightIn(max = 760.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = LifeOsPalette.Gold)
                        Column {
                            Text("Custom Reminders", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                            Text("${notifications.count { it.enabled }} active alerts", style = MaterialTheme.typography.labelMedium, color = colors.sub)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_notifications_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.sub)
                    }
                }

                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LifeOsPalette.Amber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LifeOsPalette.Amber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow notifications to deliver scheduled alerts.", style = MaterialTheme.typography.bodySmall, color = colors.ink, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("request_notif_permission_button")
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val ok = NotificationHelper.showNotification(
                                    context,
                                    "Life-OS Test Alert",
                                    "Custom notification banner is active on your device!"
                                )
                                toastInfo = if (ok) "Test notification dispatched!" else "Enable notification permission first"
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("send_test_notification_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.gold, contentColor = LifeOsPalette.FeatureInk)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Now")
                    }
                    OutlinedButton(
                        onClick = {
                            NotificationHelper.scheduleDelayedTest(context, 10L)
                            toastInfo = "Scheduled background alert for 10 seconds from now"
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("schedule_10s_test_button")
                    ) {
                        Text("Test in 10s")
                    }
                }

                if (toastInfo != null) {
                    Text(toastInfo!!, style = MaterialTheme.typography.labelMedium, color = LifeOsPalette.Emerald)
                }

                // Add New Notification toggle
                OutlinedButton(
                    onClick = {
                        editingId = null
                        formTitle = ""
                        formMsg = ""
                        formType = "time"
                        formTime = "09:00"
                        formFreq = "daily"
                        formTarget = "dashboard"
                        showCreateForm = !showCreateForm
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("new_notification_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (showCreateForm) "Hide Reminder Builder" else "Create Custom Alert")
                }

                if (showCreateForm) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.paper,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = formTitle,
                                onValueChange = { formTitle = it },
                                label = { Text("Alert Title") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = formMsg,
                                onValueChange = { formMsg = it },
                                label = { Text("Message") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = formType == "time",
                                    onClick = { formType = "time" },
                                    label = { Text("Exact Time") }
                                )
                                FilterChip(
                                    selected = formType == "interval",
                                    onClick = { formType = "interval" },
                                    label = { Text("Interval") }
                                )
                            }
                            if (formType == "time") {
                                OutlinedTextField(
                                    value = formTime,
                                    onValueChange = { formTime = it },
                                    label = { Text("Time (HH:MM 24h)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = formStartTime,
                                        onValueChange = { formStartTime = it },
                                        label = { Text("From") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = formEndTime,
                                        onValueChange = { formEndTime = it },
                                        label = { Text("To") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = formInterval,
                                        onValueChange = { formInterval = it },
                                        label = { Text("Mins") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("daily", "weekdays", "weekends", "once").forEach { freq ->
                                    FilterChip(
                                        selected = formFreq == freq,
                                        onClick = { formFreq = freq },
                                        label = { Text(freq.replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (formTitle.isNotBlank()) {
                                        val item = CustomNotificationItem(
                                            id = editingId ?: "custom-${System.currentTimeMillis()}",
                                            title = formTitle.trim(),
                                            message = formMsg.trim().ifBlank { "Scheduled Life-OS reminder." },
                                            scheduleType = formType,
                                            time = formTime.trim(),
                                            startTime = formStartTime.trim(),
                                            endTime = formEndTime.trim(),
                                            intervalMinutes = formInterval.toIntOrNull()?.coerceAtLeast(5) ?: 30,
                                            frequency = formFreq,
                                            targetTab = formTarget,
                                            enabled = true
                                        )
                                        val updated = if (editingId != null) {
                                            notifications.map { if (it.id == editingId) item else it }
                                        } else listOf(item) + notifications
                                        onSaveList(updated)
                                        showCreateForm = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_notification_button")
                            ) {
                                Text(if (editingId != null) "Save Changes" else "Save Reminder")
                            }
                        }
                    }
                }

                // Existing Notifications
                notifications.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.paper,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (item.scheduleType == "interval") LifeOsPalette.Cyan.copy(alpha = 0.14f) else LifeOsPalette.Amber.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (item.scheduleType == "interval") "Every ${item.intervalMinutes}m" else item.time,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.scheduleType == "interval") LifeOsPalette.Cyan else LifeOsPalette.Amber
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Text(item.message, style = MaterialTheme.typography.bodySmall, color = colors.sub, maxLines = 2)
                                Text(
                                    "${item.frequency.uppercase()} -> ${LifeSection.fromId(item.targetTab).label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.sub
                                )
                            }
                            Switch(
                                checked = item.enabled,
                                onCheckedChange = { checked ->
                                    onSaveList(notifications.map { if (it.id == item.id) it.copy(enabled = checked) else it })
                                }
                            )
                            IconButton(
                                onClick = {
                                    NotificationHelper.showNotification(context, item.title, item.message, item.targetTab)
                                }
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Trigger alert now", tint = colors.sub)
                            }
                            IconButton(
                                onClick = {
                                    onSaveList(notifications.filterNot { it.id == item.id })
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete reminder", tint = LifeOsPalette.Rose)
                            }
                        }
                    }
                }
            }
        }
    }
}
