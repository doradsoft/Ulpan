package com.doradsoft.ulpan.listening

import android.content.Context
import android.content.res.AssetManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Heard
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
internal fun ListeningScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val data = remember(assets) { assets.open("listening.json").bufferedReader().use { ListeningData.parse(it.readText()) } }
    ChallengeRounds(game, home, level) { age, random -> listeningRounds(data, game, age, random) }
}

internal fun listeningRounds(data: ListeningData, game: Game, level: Difficulty, random: Random): List<ListeningRound> =
    if (game == Game.HAMAN) data.dealHaman(level, random).mapIndexed { stage, calls -> ListeningRound(calls, level, stage) }
    else List(3) { stage ->
        ListeningRound(data.dealSea(level, stage, random), level, stage, data.seaWords) { data.dealSea(level, stage, Random) }
    }

/** One stage of ים יבשה, or one verse of רעשן במגילה. [again] deals new calls after a mistake at sea. */
internal class ListeningRound(
    val first: Calls, val level: Difficulty, private val stage: Int,
    private val words: List<Reading> = emptyList(), private val again: (() -> Calls)? = null,
) : Challenge {
    val haman = first.pace.noise > 0
    val run = CallRun(first)
    val rattle = Rattle()
    /** The clock of the board. It stands still while the player is away. */
    var now = 0L
        private set
    var started by mutableStateOf(stage > 0)
        private set
    /** The syllable that is heard now, or how many there are once the call was heard. */
    var syllable by mutableIntStateOf(-1)
        private set

    override val question = if (haman) Reading("הר|עי|שו רק כש|שומ|עים ה|מן", "haʁ|ʔˈi|ʃu ʁˈak kʃe|ʃom|ʔˈim ha|mˈan")
        else Reading("קפ|צו ל|צד ש|תש|מ|עו", "kif|tsˈu la|tsˈad ʃe|tiʃ|mˈe|ʔu")
    override val readings = (first.calls.map { it.spoken } + words).distinct()
    override val source = when {
        haman -> first.source ?: "מרעישים, ואז משתתקים ומקשיבים"
        level == Difficulty.BABY -> "מקשיבים וקופצים"
        first.calls.any { it.decoy } -> "לא כל מילה מקפיצה, ומי שטועה חוזר להתחלה"
        else -> "מי שטועה חוזר להתחלה"
    }
    override val varietyKey get() = first.signature
    override val hint = if (haman && level == Difficulty.BABY) null else TimedHint(5000)
    override val minimumHeight = 520.dp
    override val progressValue get() = run.index

    fun move(to: Int) {
        if (run.phase == CallPhase.READY || run.phase == CallPhase.DONE || run.phase == CallPhase.MISSED && !haman) return
        run.move(to)
    }

    fun strike() = rattle.burst(now)

    override fun onNumber(index: Int): Boolean? {
        if (haman) { if (index == 0) strike() } else if (index < 2) move(index)
        return null
    }

    fun begin() { started = true }

    internal fun tick() {
        now += TICK
        if (haman) move(if (rattle.on(now)) LAND else SEA)
        val before = run.attempt
        run.tick(TICK)
        // Nothing of the next call was heard yet.
        if (run.attempt != before) syllable = -1
    }

    /** Reads the call of now. The run hears when its key word begins and when it ends. */
    private suspend fun recite(reader: BoardReader<Reading>) {
        fun going() = run.phase == CallPhase.LISTEN || run.phase == CallPhase.OPEN
        val reading = run.call.spoken
        fun reached(index: Int) {
            if (!going()) return
            syllable = index
            if (index >= run.call.key) run.open()
        }
        while (going()) {
            run.rewind()
            syllable = -1
            when (reader.narrate(reading, ::reached)) {
                // Without a voice the words still come one after the other.
                Heard.SILENT -> for (index in reading.syllables.indices) {
                    reached(index)
                    delay(210)
                }
                // The player asked for the question again. The call waits for its end.
                Heard.STOPPED -> {
                    do delay(200) while (!reader.idle)
                    continue
                }
                Heard.WHOLE -> Unit
            }
            if (!going()) return
            run.spoken()
            syllable = reading.syllables.size
            return
        }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        val focused = LocalWindowInfo.current.isWindowFocused
        val active = started && !solved && focused && state.isAtLeast(Lifecycle.State.RESUMED)
        val phase = run.phase
        LaunchedEffect(active, phase == CallPhase.READY) {
            if (!active || run.phase != CallPhase.READY) return@LaunchedEffect
            // Later stages start by themselves, after their question.
            delay(if (stage > 0) 700 else 250)
            while (!reader.idle) delay(100)
            run.start()
        }
        LaunchedEffect(active, run.attempt) { if (active && run.attempt > 0) recite(reader) }
        LaunchedEffect(active) {
            while (active) {
                delay(TICK)
                // The time stands still while the question is read again.
                if (reader.idle || run.phase == CallPhase.LISTEN || run.phase == CallPhase.OPEN || run.phase == CallPhase.MISSED) tick()
            }
        }
        LaunchedEffect(phase) {
            if (phase == CallPhase.DONE) answer(true)
            if (phase == CallPhase.MISSED) answer(false)
        }
        LaunchedEffect(active, phase) {
            if (!active || phase != CallPhase.MISSED) return@LaunchedEffect
            delay(2500)
            // Whoever still makes noise is not ready to listen.
            while (!reader.idle || haman && run.place == LAND) delay(100)
            syllable = -1
            run.retry(again?.invoke() ?: run.round)
        }
        val noisy = haman && run.place == LAND && active
        if (haman) Shaking(active) { rattle.pulse(now) }
        Sounds(noisy, !haman && run.place == SEA, reader.soundOn && active)
        // Left and right are the same for everyone.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (haman) Shul(this@ListeningRound, solved, noisy) else Shore(this@ListeningRound, solved)
                if (!started) StartButton {
                    reader.stop()
                    begin()
                }
            }
        }
    }

    private companion object { const val TICK = 40L }
}

/** Feels the phone itself. */
@Composable
private fun Shaking(active: Boolean, pulse: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(context, active) {
        if (!active) return@DisposableEffect onDispose {}
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val linear = manager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val sensor = linear ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            var last = 0L
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                val all = sqrt(x * x + y * y + z * z)
                val force = if (linear != null) all else kotlin.math.abs(all - SensorManager.GRAVITY_EARTH)
                if (force < 9 || event.timestamp - last < 80_000_000) return
                last = event.timestamp
                pulse()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager?.unregisterListener(listener) }
    }
}

private class BoardSounds(assets: AssetManager) : AutoCloseable {
    private val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val samples = listOf("gragger.wav", "splash.wav").associateWith { name ->
        try {
            assets.openFd(name).use { pool.load(it, 1) }
        } catch (error: IOException) {
            Log.w("Ulpan", "Could not load $name", error)
            0
        }
    }

    /** Returns the stream, or 0 when the sound can't play. */
    fun play(name: String, loop: Boolean) = samples.getValue(name).let { if (it == 0) 0 else pool.play(it, 1f, 1f, 1, if (loop) -1 else 0, 1f) }
    fun stop(stream: Int) = pool.stop(stream)
    override fun close() = pool.release()
}

@Composable
private fun Sounds(noisy: Boolean, swimming: Boolean, on: Boolean) {
    val assets = LocalContext.current.assets
    val sounds = remember(assets) { BoardSounds(assets) }
    DisposableEffect(sounds) { onDispose { sounds.close() } }
    DisposableEffect(sounds, noisy, on) {
        val stream = if (noisy && on) sounds.play("gragger.wav", true) else 0
        onDispose { if (stream != 0) sounds.stop(stream) }
    }
    LaunchedEffect(sounds, swimming) { if (swimming && on) sounds.play("splash.wav", false) }
}
