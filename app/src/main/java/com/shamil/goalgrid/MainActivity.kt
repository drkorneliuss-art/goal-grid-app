package com.shamil.goalgrid

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.shamil.goalgrid.reminders.ReminderScheduler
import com.shamil.goalgrid.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val screenRequest = mutableStateOf<Screen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        ReminderScheduler.ensureChannel(this)
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            val dark = isDark(state.settings.theme)
            val snackbar = remember { SnackbarHostState() }
            var screen by rememberSaveable { mutableStateOf(Screen.GRID) }
            var wizardStep by rememberSaveable { mutableStateOf<Int?>(null) }
            var wizardChecked by rememberSaveable { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(screenRequest.value) { screenRequest.value?.let { screen = it; wizardStep = null; screenRequest.value = null } }
            LaunchedEffect(state.loaded, state.model) {
                if (state.loaded && !wizardChecked && state.model.spheres.size == 8) {
                    wizardChecked = true
                    if (!state.settings.wizardDone && state.model.isEmpty && screen == Screen.GRID) wizardStep = state.settings.wizardStep
                }
            }

            val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshSystem() }
            val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                if (uri != null) scope.launch {
                    val ok = runCatching { val json = vm.exportJson(); withContext(Dispatchers.IO) { contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) } } }.isSuccess
                    snackbar.showSnackbar(if (ok) "Резервная копия сохранена" else "Не удалось сохранить файл")
                }
            }
            val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) scope.launch {
                    val text = withContext(Dispatchers.IO) { runCatching { contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }.getOrNull() }
                    val r = if (text == null) Result.failure(IllegalStateException("Не удалось прочитать файл")) else vm.importJson(text)
                    snackbar.showSnackbar(r.fold({ "Данные восстановлены" }, { "Ошибка импорта: ${it.message}" }))
                }
            }

            val actions = Actions(
                toggle = vm::toggle, setGoal = vm::setGoal, renameSphere = vm::renameSphere, renameHabit = vm::renameHabit,
                setFocus = vm::setFocus, fillExample = vm::fillExample,
                openWizard = { wizardStep = 0 },
                shareGrid = {
                    lifecycleScope.launch {
                        val bmp = withContext(Dispatchers.Default) { GridImage.render(state.model, state.doneToday) }
                        runCatching { GridImage.share(this@MainActivity, bmp) }.onFailure { snackbar.showSnackbar("Не удалось поделиться: ${it.message}") }
                    }
                },
                updateSettings = vm::updateSettings,
                exportJson = { exportLauncher.launch("setka_tseley_${LocalDate.now()}.json") },
                importJson = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                requestNotifications = { if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) },
                openExactAlarmSettings = {
                    if (Build.VERSION.SDK_INT >= 31) runCatching { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) }
                },
                openBatterySettings = {
                    runCatching { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) }
                        .onFailure { runCatching { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }
                },
                openAppSettings = {
                    runCatching { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
                },
                pickTime = {
                    TimePickerDialog(this, { _, h, m -> vm.updateSettings { it.copy(reminderHour = h, reminderMinute = m) } },
                        state.settings.reminderHour, state.settings.reminderMinute, true).show()
                },
            )

            GoalGridTheme(dark) {
                GoalGridApp(
                    state = state, actions = actions, screen = screen, onScreen = { screen = it },
                    wizardStep = wizardStep,
                    onWizardStep = { s -> wizardStep = s; vm.updateSettings { it.copy(wizardStep = s) } },
                    onWizardFinish = { wizardStep = null; vm.updateSettings { it.copy(wizardDone = true, wizardStep = 0) } },
                    dark = dark, snackbar = snackbar,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.refreshSystem()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getStringExtra(ReminderScheduler.EXTRA_SCREEN) == ReminderScheduler.SCREEN_TODAY) {
            screenRequest.value = Screen.TODAY
            intent.removeExtra(ReminderScheduler.EXTRA_SCREEN)
        }
    }
}
