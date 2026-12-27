package com.doradsoft.ulpan.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import java.util.regex.Pattern

private const val APP = "com.doradsoft.ulpan"
private const val WAIT = 20_000L

/** The moments a player waits for the library. tools/perf_check.py holds their limits. */
class HomeBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    private val play = By.text("משחקים")
    private val back = By.desc("לאולפן")

    private fun MacrobenchmarkScope.await(target: BySelector) =
        checkNotNull(device.wait(Until.findObject(target), WAIT)) { "$target did not appear" }

    private fun MacrobenchmarkScope.openLibrary() {
        killProcess()
        startActivityAndWait()
        await(play)
    }

    @Test
    fun openApp() = rule.measureRepeated(
        packageName = APP,
        metrics = listOf(StartupTimingMetric()),
        // Compile ahead of time, so the numbers don't depend on when the JIT kicks in.
        compilationMode = CompilationMode.Full(),
        startupMode = StartupMode.COLD,
        iterations = 8,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }

    @Test
    fun returnHome() = rule.measureRepeated(
        packageName = APP,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Full(),
        iterations = 10,
        setupBlock = {
            openLibrary()
            // The opening card of the first row shows without scrolling.
            await(By.text(Pattern.compile("חיבור.*", Pattern.DOTALL))).click()
            await(back)
            device.waitForIdle()
        },
    ) {
        await(back).click()
        await(play)
        device.waitForIdle()
    }

    @Test
    fun scrollLibrary() = rule.measureRepeated(
        packageName = APP,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Full(),
        iterations = 6,
        setupBlock = { openLibrary() },
    ) {
        val x = device.displayWidth / 20
        repeat(5) {
            device.swipe(x, device.displayHeight * 4 / 5, x, device.displayHeight / 5, 20)
        }
        device.waitForIdle()
    }
}
