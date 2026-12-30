package com.doradsoft.ulpan.benchmark

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Condition
import androidx.test.uiautomator.UiDevice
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

    @Test
    fun wheelLibrary() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val portrait = device.displayHeight > device.displayWidth
        try {
            rule.measureRepeated(
                packageName = APP,
                metrics = listOf(FrameTimingMetric()),
                compilationMode = CompilationMode.Full(),
                iterations = 6,
                setupBlock = {
                    // A phone launcher can force portrait between benchmark processes.
                    // Rotate with Ulpan in front and wait for its new window before timing.
                    openLibrary()
                    if (portrait && device.displayHeight > device.displayWidth) device.setOrientationLandscape()
                    val wide = Condition<UiDevice, Boolean> { it.displaySizeDp.x >= 820 }
                    check(device.wait(wide, WAIT) == true) { "Expected a wide library, got ${device.displaySizeDp} dp" }
                    await(play)
                    device.waitForIdle()
                },
            ) {
                val start = await(play).visibleBounds.top
                wheel(-2f, 24)
                check(device.wait(Until.gone(play), WAIT)) { "The wheel did not move past the welcome row" }
                // A few extra notches absorb rounding and any motion still settling at reversal.
                wheel(2f, 28)
                device.waitForIdle()
                check(await(play).visibleBounds.top == start) { "The wheel did not return to the top" }
            }
        } finally {
            if (portrait) {
                device.setOrientationPortrait()
                device.unfreezeRotation()
            }
        }
    }

    private fun MacrobenchmarkScope.wheel(delta: Float, notches: Int) {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val mouse = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        }
        val position = MotionEvent.PointerCoords().apply {
            x = device.displayWidth / 2f
            y = device.displayHeight / 2f
            setAxisValue(MotionEvent.AXIS_VSCROLL, delta)
        }
        repeat(notches) {
            val now = SystemClock.uptimeMillis()
            val event = MotionEvent.obtain(
                now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(mouse), arrayOf(position),
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0,
            )
            try {
                check(automation.injectInputEvent(event, false)) { "Mouse wheel injection failed" }
            } finally {
                event.recycle()
            }
            SystemClock.sleep(40)
        }
    }
}
