package com.example.alarmclock.ui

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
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
import com.example.alarmclock.data.DayOfWeekMask
import java.time.DayOfWeek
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

    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val timePickerState = rememberTimePickerState(
        initialHour = state.hour,
        initialMinute = state.minute,
        is24Hour = is24
    )

    androidx.compose.runtime.LaunchedEffect(state.hour, state.minute) {
        timePickerState.hour = state.hour
        timePickerState.minute = state.minute
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = if (state.id == 0L) "Add alarm" else "Edit alarm") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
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

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Repeat", style = MaterialTheme.typography.titleLarge)
            DayOfWeekSelector(
                selected = state.selectedDays,
                onToggle = viewModel::toggleDay
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Every other week")
                    Text(text = "Only when days are selected", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = state.everyOtherWeek,
                    onCheckedChange = viewModel::setEveryOtherWeek,
                    enabled = state.selectedDays.isNotEmpty()
                )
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
