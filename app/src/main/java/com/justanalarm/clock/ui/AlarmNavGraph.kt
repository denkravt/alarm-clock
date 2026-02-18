package com.justanalarm.clock.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.justanalarm.clock.AppContainer

@Composable
fun AlarmNavGraph(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "alarms") {
        composable("alarms") {
            val viewModel: AlarmListViewModel = viewModel(factory = AlarmListViewModel.Factory(container))
            AlarmListScreen(
                viewModel = viewModel,
                onAddAlarm = { navController.navigate("edit/0") },
                onEditAlarm = { alarmId -> navController.navigate("edit/$alarmId") },
                onAddCalendarAlarm = { navController.navigate("calendar") },
                onOpenSettings = { navController.navigate("settings") }
            )
        }
        composable(
            route = "edit/{alarmId}",
            arguments = listOf(navArgument("alarmId") { type = NavType.LongType })
        ) { entry ->
            val alarmId = entry.arguments?.getLong("alarmId") ?: 0L
            val viewModel: AlarmEditViewModel = viewModel(
                factory = AlarmEditViewModel.Factory(container, alarmId)
            )
            AlarmEditScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "editEvent?eventId={eventId}&eventStartUtcMillis={eventStartUtcMillis}&eventTitle={eventTitle}&eventAllDay={eventAllDay}",
            arguments = listOf(
                navArgument("eventId") { type = NavType.LongType; defaultValue = 0L },
                navArgument("eventStartUtcMillis") { type = NavType.LongType; defaultValue = 0L },
                navArgument("eventTitle") { type = NavType.StringType; defaultValue = "" },
                navArgument("eventAllDay") { type = NavType.BoolType; defaultValue = false }
            )
        ) { entry ->
            val eventId = entry.arguments?.getLong("eventId") ?: 0L
            val eventStart = entry.arguments?.getLong("eventStartUtcMillis") ?: 0L
            val eventTitle = entry.arguments?.getString("eventTitle").orEmpty()
            val eventAllDay = entry.arguments?.getBoolean("eventAllDay") ?: false
            val viewModel: AlarmEditViewModel = viewModel(
                factory = AlarmEditViewModel.Factory(
                    container = container,
                    alarmId = 0L,
                    calendarEventId = eventId.takeIf { it > 0 },
                    calendarEventStartUtcMillis = eventStart.takeIf { it > 0 },
                    calendarEventTitle = eventTitle,
                    calendarEventAllDay = eventAllDay
                )
            )
            AlarmEditScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("calendar") {
            val viewModel: CalendarEventPickerViewModel =
                viewModel(factory = CalendarEventPickerViewModel.Factory(container))
            CalendarEventPickerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEditEvent = { event ->
                    val title = Uri.encode(event.title)
                    navController.navigate(
                        "editEvent?eventId=${event.id}" +
                            "&eventStartUtcMillis=${event.startUtcMillis}" +
                            "&eventTitle=$title" +
                            "&eventAllDay=${event.allDay}"
                    )
                }
            )
        }
        composable("settings") {
            val themeMode by container.settingsRepository.themeMode.collectAsState()
            SettingsScreen(
                themeMode = themeMode,
                onThemeModeChange = { container.settingsRepository.setThemeMode(it) },
                onBack = { navController.popBackStack() },
                onOpenPrivacyPolicy = { navController.navigate("privacy") }
            )
        }
        composable("privacy") {
            PrivacyPolicyScreen(onBack = { navController.popBackStack() })
        }
    }
}
