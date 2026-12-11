package com.shamil.goalgrid.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(val title: String, val icon: ImageVector) {
    GRID("Сетка", Icons.Filled.GridOn), TODAY("Сегодня", Icons.Filled.TaskAlt), STATS("Статистика", Icons.Filled.BarChart), SETTINGS("Настройки", Icons.Filled.Settings)
}

@Composable
fun GoalGridApp(
    state: UiState,
    actions: Actions,
    screen: Screen,
    onScreen: (Screen) -> Unit,
    wizardStep: Int?,
    onWizardStep: (Int) -> Unit,
    onWizardFinish: () -> Unit,
    dark: Boolean,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    if (wizardStep != null) {
        BackHandler { if (wizardStep > 0) onWizardStep(wizardStep - 1) else onWizardFinish() }
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { pad ->
            Box(Modifier.padding(pad)) { WizardScreen(state, wizardStep, actions, onWizardStep, onWizardFinish) }
        }
        return
    }
    BackHandler(enabled = screen != Screen.GRID) { onScreen(Screen.GRID) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Screen.entries.forEach { s ->
                    NavigationBarItem(selected = s == screen, onClick = { onScreen(s) }, icon = { Icon(s.icon, null) }, label = { Text(s.title) })
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (screen) {
                Screen.GRID -> GridScreen(state, actions, dark)
                Screen.TODAY -> TodayScreen(state, actions, dark)
                Screen.STATS -> StatsScreen(state)
                Screen.SETTINGS -> SettingsScreen(state, actions)
            }
        }
    }
}
