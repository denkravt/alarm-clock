package com.justanalarm.clock.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.justanalarm.clock.data.AlarmEntity
import com.justanalarm.clock.permissions.PermissionUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    viewModel: AlarmListViewModel,
    onAddAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onAddCalendarAlarm: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val alarms by viewModel.alarms.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var needsNotification by remember { mutableStateOf(false) }
    var needsExactAlarm by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        needsNotification = PermissionUtils.needsNotificationPermission() &&
            !PermissionUtils.isNotificationPermissionGranted(context)
        needsExactAlarm = PermissionUtils.needsExactAlarmPermission(context)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshPermissions() }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        refreshPermissions()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Alarm") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.width(56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        onClick = onAddCalendarAlarm
                    ) {
                        Icon(imageVector = Icons.Default.Event, contentDescription = "Calendar alarm")
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                        thickness = 1.dp
                    )
                    IconButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        onClick = onAddAlarm
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add alarm")
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PermissionBanners(
                needsNotification = needsNotification,
                needsExactAlarm = needsExactAlarm,
                onRequestNotification = {
                    notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                },
                onOpenExactAlarmSettings = {
                    ContextCompat.startActivity(
                        context,
                        PermissionUtils.exactAlarmSettingsIntent(),
                        null
                    )
                }
            )

            if (alarms.isEmpty()) {
                EmptyState()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 152.dp)
                ) {
                    items(alarms) { alarm ->
                        AlarmListItem(
                            alarm = alarm,
                            onToggle = { enabled -> viewModel.toggleAlarm(alarm, enabled) },
                            onClick = { onEditAlarm(alarm.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBanners(
    needsNotification: Boolean,
    needsExactAlarm: Boolean,
    onRequestNotification: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
) {
    if (needsNotification) {
        PermissionCard(
            title = "Enable notifications",
            message = "Allow notifications so alarms can show full-screen alerts.",
            actionLabel = "Allow",
            onAction = onRequestNotification
        )
    }

    if (needsExactAlarm) {
        PermissionCard(
            title = "Allow exact alarms",
            message = "Enable exact alarms so alarms fire on time.",
            actionLabel = "Open settings",
            onAction = onOpenExactAlarmSettings
        )
    }
}

@Composable
private fun PermissionCard(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(text = message, style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                text = actionLabel,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 16.dp)
                    .clickable { onAction() }
            )
        }
    }
}

@Composable
private fun AlarmListItem(
    alarm: AlarmEntity,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val timeText = AlarmUiFormatter.formatTime(context, alarm.hour, alarm.minute)
    val daysText = AlarmUiFormatter.formatDays(
        alarm.daysOfWeekMask,
        alarm.repeatIntervalUnit,
        alarm.repeatIntervalWeeks,
        alarm.startDateEpochDay
    )
    ListItem(
        headlineContent = {
            Text(text = timeText, style = MaterialTheme.typography.displayLarge)
        },
        supportingContent = {
            val label = if (alarm.label.isBlank()) daysText else "${alarm.label} • $daysText"
            Text(text = label)
        },
        trailingContent = {
            Switch(checked = alarm.enabled, onCheckedChange = onToggle)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "No alarms yet", style = MaterialTheme.typography.headlineMedium)
        Text(text = "Tap + to add an alarm.")
    }
}
