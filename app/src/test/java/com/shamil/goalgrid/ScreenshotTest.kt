package com.shamil.goalgrid

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.shamil.goalgrid.data.AppSettings
import com.shamil.goalgrid.data.GoalEntity
import com.shamil.goalgrid.data.HabitEntity
import com.shamil.goalgrid.data.Ids
import com.shamil.goalgrid.data.Presets
import com.shamil.goalgrid.data.SphereEntity
import com.shamil.goalgrid.ui.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

/** Снимки экранов без устройства. Запуск: SCREENSHOT_DIR=… ./gradlew testDebugUnitTest --tests '*Screenshot*' */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val dir = System.getenv("SCREENSHOT_DIR").orEmpty()
    private val today = LocalDate.of(2026, 12, 11).toEpochDay()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        assumeTrue(dir.isNotEmpty())
        rule.setContent { GoalGridTheme(dark) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() } } }
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun model(filledSpheres: Int = 8): GridModel {
        val spheres = (0 until 8).map { SphereEntity(Ids.sphere(it), it, if (it < filledSpheres) Presets.example[it].title else "") }
        val habits = (0 until 8).flatMap { s -> (0 until 8).map { h ->
            HabitEntity(Ids.habit(s, h), Ids.sphere(s), h, if (s < filledSpheres) Presets.example[s].habits[h] else "", focus = (s == 0 && h == 7) || (s == 1 && h == 0))
        } }
        return GridModel(Presets.EXAMPLE_GOAL, spheres, habits)
    }

    private fun marks(): List<Pair<Long, Long>> {
        val r = Random(7)
        val out = mutableListOf<Pair<Long, Long>>()
        for (d in 0 until 100) {
            val day = today - d
            if (d in 20..22 || d in 50..53) continue // пропуски
            val intensity = if (d < 12) 0.45 else 0.25
            for (s in 0 until 8) for (h in 0 until 8) {
                val bias = if (s == 0 || s == 2) 0.25 else 0.0
                if (d == 0 && r.nextDouble() > 0.6) continue
                if (r.nextDouble() < intensity + bias) out += Ids.habit(s, h) to day
            }
        }
        return out
    }

    private fun state(settings: AppSettings = AppSettings(wizardDone = true, reminderEnabled = true), m: GridModel = model(), mk: List<Pair<Long, Long>> = marks()) =
        UiState(true, m, mk, today, settings, exactAlarms = false, notificationsAllowed = true, batteryOptimized = true)

    @Test fun s01_grid_light() = shot("01_grid_light", false) { GoalGridApp(state(), Actions(), Screen.GRID, {}, null, {}, {}, false) }
    @Test fun s02_grid_dark() = shot("02_grid_dark", true) { GoalGridApp(state(), Actions(), Screen.GRID, {}, null, {}, {}, true) }
    @Test fun s03_block_sphere() = shot("03_block_son", false) { Surface { BlockContent(BlockTarget.Sphere(0), state(), false, {}, {}, {}, {}) } }
    @Test fun s04_today() = shot("04_today_light", false) { GoalGridApp(state(), Actions(), Screen.TODAY, {}, null, {}, {}, false) }
    @Test fun s05_today_focus_dark() = shot("05_today_focus_dark", true) {
        GoalGridApp(state(AppSettings(focusMode = true, wizardDone = true)), Actions(), Screen.TODAY, {}, null, {}, {}, true)
    }
    @Test fun s06_stats() = shot("06_stats_light", false) { GoalGridApp(state(), Actions(), Screen.STATS, {}, null, {}, {}, false) }
    @Test fun s07_settings() = shot("07_settings_dark", true) { GoalGridApp(state(), Actions(), Screen.SETTINGS, {}, null, {}, {}, true) }
    @Test fun s08_wizard_spheres() = shot("08_wizard_spheres", false) {
        GoalGridApp(state(m = model(filledSpheres = 3), mk = emptyList()), Actions(), Screen.GRID, {}, WizardSteps.SPHERES, {}, {}, false)
    }
    @Test fun s09_wizard_habits() = shot("09_wizard_habits", false) {
        GoalGridApp(state(m = model(filledSpheres = 8), mk = emptyList()), Actions(), Screen.GRID, {}, WizardSteps.habitsStep(0), {}, {}, false)
    }
    @Test fun s10_grid_empty() = shot("10_grid_empty_light", false) {
        GoalGridApp(state(m = GridModel("", (0 until 8).map { SphereEntity(Ids.sphere(it), it) }, (0 until 64).map { HabitEntity(100L + it, Ids.sphere(it / 8), it % 8) }), mk = emptyList()),
            Actions(), Screen.GRID, {}, null, {}, {}, false)
    }

    @Test fun s11_export_png() {
        assumeTrue(dir.isNotEmpty())
        val st = state()
        val bmp = GridImage.render(st.model, st.doneToday, 1440)
        File(dir).mkdirs()
        File(dir, "11_export_grid.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
