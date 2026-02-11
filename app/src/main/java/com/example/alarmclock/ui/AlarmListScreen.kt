package com.example.alarmclock.ui

import android.content.Context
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.example.alarmclock.data.AlarmEntity
import com.example.alarmclock.permissions.PermissionUtils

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

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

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
            PermissionBanners(context = context, onRequestNotification = {
                notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            })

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
    context: Context,
    onRequestNotification: () -> Unit,
) {
    val needsNotification = PermissionUtils.needsNotificationPermission() &&
        !PermissionUtils.isNotificationPermissionGranted(context)
    val needsExactAlarm = PermissionUtils.needsExactAlarmPermission(context)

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
            onAction = {
                ContextCompat.startActivity(
                    context,
                    PermissionUtils.exactAlarmSettingsIntent(),
                    null
                )
            }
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
