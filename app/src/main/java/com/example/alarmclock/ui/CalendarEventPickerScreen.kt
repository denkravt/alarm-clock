package com.example.alarmclock.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.alarmclock.data.CalendarEvent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarEventPickerScreen(
    viewModel: CalendarEventPickerViewModel,
    onBack: () -> Unit,
    onEditEvent: (CalendarEvent) -> Unit,
) {
    val events by viewModel.events.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val localContext = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshEvents()
        }
    }

    val hasPermission = ContextCompat.checkSelfPermission(
        localContext,
        Manifest.permission.READ_CALENDAR
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            viewModel.refreshEvents()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Calendar alarms") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!hasPermission) {
                CalendarPermissionState(onGrant = {
                    permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                })
            } else if (loading) {
                LoadingState()
            } else if (events.isEmpty()) {
                EmptyCalendarState()
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    items(events) { event ->
                        CalendarEventRow(event = event, onSelect = {
                            onEditEvent(event)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarEventRow(event: CalendarEvent, onSelect: () -> Unit) {
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    val start = Instant.ofEpochMilli(event.startUtcMillis)
        .atZone(ZoneId.systemDefault())
    val timeText = if (event.allDay) "All day" else start.format(timeFormatter)
    val subtitle = "${event.calendarName} • ${start.format(dateFormatter)} • $timeText"
    val glassSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    val glassBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onSelect() }
            .border(1.dp, glassBorder, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = glassSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = event.title.ifBlank { "Untitled event" }, style = MaterialTheme.typography.titleLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun CalendarPermissionState(onGrant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Calendar access needed", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Grant access to show upcoming events and create alarms.",
            modifier = Modifier.padding(top = 8.dp)
        )
        androidx.compose.material3.Button(
            modifier = Modifier.padding(top = 16.dp),
            onClick = onGrant
        ) {
            Text(text = "Allow access")
        }
    }
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Loading events...", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun EmptyCalendarState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "No upcoming events", style = MaterialTheme.typography.headlineMedium)
        Text(text = "Check back later or add events to your calendar.")
    }
}
