package com.justanalarm.clock.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.justanalarm.clock.data.CalendarEvent
import com.justanalarm.clock.data.CalendarInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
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
    val calendars by viewModel.calendars.collectAsState()
    val selectedCalendarId by viewModel.selectedCalendarId.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val localContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            localContext,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    var hasPermission by remember { mutableStateOf(hasCalendarPermission()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    DisposableEffect(lifecycleOwner, localContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasCalendarPermission()
                if (hasPermission != granted) {
                    hasPermission = granted
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            viewModel.refreshEvents()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Calendar Events") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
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
            } else {
                CalendarSelector(
                    calendars = calendars,
                    selectedCalendarId = selectedCalendarId,
                    onCalendarSelected = { viewModel.selectCalendar(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                if (loading) {
                    LoadingState(modifier = Modifier.weight(1f))
                } else if (events.isEmpty()) {
                    EmptyCalendarState(modifier = Modifier.weight(1f))
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarSelector(
    calendars: List<CalendarInfo>,
    selectedCalendarId: Long?,
    onCalendarSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = calendars.firstOrNull { it.id == selectedCalendarId }?.name ?: "All calendars"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(text = "Calendar") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = modifier.menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(text = "All calendars") },
                onClick = {
                    expanded = false
                    onCalendarSelected(null)
                },
                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
            )
            calendars.forEach { calendar ->
                DropdownMenuItem(
                    text = { Text(text = calendar.name) },
                    onClick = {
                        expanded = false
                        onCalendarSelected(calendar.id)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

@Composable
private fun CalendarEventRow(event: CalendarEvent, onSelect: () -> Unit) {
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    val zone = if (event.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(event.startUtcMillis).atZone(zone)
    val timeText = if (event.allDay) "All day" else start.format(timeFormatter)
    val subtitle = "${event.calendarName} • ${start.format(dateFormatter)} • $timeText"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable { onSelect() }
            .padding(16.dp)
    ) {
        Text(text = event.title.ifBlank { "Untitled event" }, style = MaterialTheme.typography.titleLarge)
        Text(text = subtitle, style = MaterialTheme.typography.bodyLarge)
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
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Loading events...", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun EmptyCalendarState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "No upcoming events", style = MaterialTheme.typography.headlineMedium)
        Text(text = "Check back later or add events to your calendar.")
    }
}
