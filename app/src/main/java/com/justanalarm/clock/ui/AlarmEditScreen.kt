package com.justanalarm.clock.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.graphics.Color
import com.justanalarm.clock.data.DayOfWeekMask
import com.justanalarm.clock.data.RepeatIntervalUnit
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditScreen(
    viewModel: AlarmEditViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val toneTitle = remember(state.toneUri) {
        val uri = state.toneUri?.let(Uri::parse)
        if (uri == null) {
            "Default"
        } else {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "Default"
        }
    }
    val tonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            viewModel.updateTone(uri?.toString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = if (state.id == 0L) "Add alarm" else "Edit alarm") },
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
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(text = AlarmUiFormatter.formatTime(context, state.hour, state.minute), style = MaterialTheme.typography.displayLarge)
            Button(onClick = { showPicker = true }) {
                Text(text = "Change time")
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = state.label,
                onValueChange = viewModel::updateLabel,
                label = { Text(text = "Label") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Alarm tone")
                    Text(text = toneTitle, style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = {
                    val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    val existingUri = state.toneUri?.let(Uri::parse) ?: defaultUri
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultUri)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                    }
                    tonePickerLauncher.launch(intent)
                }) {
                    Text(text = "Change")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Snooze", style = MaterialTheme.typography.titleLarge)
            SnoozePresetSelector(
                selectedMinutes = state.snoozeMinutes,
                onSelect = viewModel::updateSnoozeMinutes
            )

            val startDateEpochDay = state.startDateEpochDay
            if (state.selectedDays.isEmpty() && startDateEpochDay != null) {
                val eventDateLabel = LocalDate.ofEpochDay(startDateEpochDay)
                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Date", style = MaterialTheme.typography.titleLarge)
                Text(text = eventDateLabel, style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Repeat", style = MaterialTheme.typography.titleLarge)
            DayOfWeekSelector(
                selected = state.selectedDays,
                onToggle = viewModel::toggleDay
            )

            if (state.selectedDays.isEmpty()) {
                RepeatIntervalSelector(
                    selectedUnit = state.repeatIntervalUnit,
                    onSelect = viewModel::setRepeatIntervalUnit
                )
                if (state.repeatIntervalUnit != RepeatIntervalUnit.NONE) {
                    RepeatIntervalStepper(
                        value = state.repeatIntervalValue,
                        unitLabel = if (state.repeatIntervalUnit == RepeatIntervalUnit.MINUTES) "minutes" else "hours",
                        onDecrease = viewModel::decrementRepeatIntervalValue,
                        onIncrease = viewModel::incrementRepeatIntervalValue
                    )
                }
            } else {
                RepeatIntervalStepper(
                    value = state.repeatIntervalValue,
                    unitLabel = "weeks",
                    onDecrease = viewModel::decrementRepeatIntervalValue,
                    onIncrease = viewModel::incrementRepeatIntervalValue
                )
            }

            if (state.selectedDays.isNotEmpty()) {
                val startDateLabel = state.startDateEpochDay?.let { epochDay ->
                    LocalDate.ofEpochDay(epochDay)
                        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                } ?: "Not set"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "Start date")
                        Text(text = startDateLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { showDatePicker = true }) {
                        Text(text = "Select date")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.save(onBack) }
            ) {
                Text(text = "Save")
            }

            if (state.id != 0L) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.delete(onBack) }
                ) {
                    Text(text = "Delete")
                }
            }
        }
    }

    if (showPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.hour,
            initialMinute = state.minute,
            is24Hour = is24
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateTime(timePickerState.hour, timePickerState.minute)
                    showPicker = false
                }) {
                    Text(text = "Done")
                }
            },
            dismissButton = {
                Button(onClick = { showPicker = false }) {
                    Text(text = "Cancel")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    if (showDatePicker) {
        val zoneId = ZoneOffset.UTC
        val initialDateMillis = state.startDateEpochDay?.let { epochDay ->
            LocalDate.ofEpochDay(epochDay).atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.startDateEpochDay != null) {
                        TextButton(onClick = {
                            viewModel.updateStartDate(null)
                            showDatePicker = false
                        }) {
                            Text(text = "Clear")
                        }
                    }
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(zoneId)
                                .toLocalDate()
                            viewModel.updateStartDate(selectedDate.toEpochDay())
                        }
                        showDatePicker = false
                    }) {
                        Text(text = "OK")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = "Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DayOfWeekSelector(
    selected: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        items(DayOfWeekMask.orderedDays()) { day ->
            val label = day.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            FilterChip(
                selected = selected.contains(day),
                onClick = { onToggle(day) },
                label = { Text(text = label) }
            )
        }
    }
}

@Composable
private fun RepeatIntervalSelector(
    selectedUnit: String,
    onSelect: (String) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 12.dp)
    ) {
        items(
            listOf(
                "No repeat" to RepeatIntervalUnit.NONE,
                "Minutes" to RepeatIntervalUnit.MINUTES,
                "Hours" to RepeatIntervalUnit.HOURS
            )
        ) { (label, unit) ->
            FilterChip(
                selected = selectedUnit == unit,
                onClick = { onSelect(unit) },
                label = { Text(text = label) }
            )
        }
    }
}

@Composable
private fun SnoozePresetSelector(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp)
    ) {
        items(listOf(5, 10, 15)) { minutes ->
            FilterChip(
                selected = selectedMinutes == minutes,
                onClick = { onSelect(minutes) },
                label = { Text(text = "$minutes min") }
            )
        }
    }
}

@Composable
private fun RepeatIntervalStepper(
    value: Int,
    unitLabel: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(text = "Repeat every")
            Text(text = "$value $unitLabel", style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onDecrease, enabled = value > 1) {
                Text(text = "-")
            }
            TextButton(onClick = onIncrease) {
                Text(text = "+")
            }
        }
    }
}
