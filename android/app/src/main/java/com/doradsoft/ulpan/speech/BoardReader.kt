package com.doradsoft.ulpan.speech

import com.doradsoft.ulpan.Analytics
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.LocalGameOptions
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

// Serialize model loads even if an activity is recreated during inference.
private val synthesis = Dispatchers.Default.limitedParallelism(1)

/** How a line that a board waits for ended. */
internal enum class Heard { WHOLE, SILENT, STOPPED }

class BoardReader<K : Any>(
    private val readings: Map<K, Reading>,
    private val prompts: List<Reading>,
    private val scope: CoroutineScope,
    private val assets: AssetManager,
    private val soundEnabled: State<Boolean>,
    private val level: Difficulty,
) {
    internal val soundOn get() = soundEnabled.value
    // A photo and its matching name share one utterance for this board only.
    private val clips = (prompts + readings.values).distinct().associateWith { CompletableDeferred<SpeechClip?>() }
    private val answers = AnswerReadings { assets.open(it).bufferedReader().use { file -> file.readText() } }
    // Only accessed on the serial synthesis dispatcher. New answers can use the
    // board's open session between inferences, without loading two copies of Noa.
    private var warming: NoaVoice? = null
    private val previewClips = mutableMapOf<Reading, SpeechClip>()
    private var playback: Job? = null
    private val choices = ChoiceSpeech(scope, { speak(it) }, ::applaud)
    /** Names that wait for the one that is read now. */
    private val following = ArrayDeque<Reading>()
    private var polite = false
    private val lifted = Lifted()
    /** Whether an answer waits for the names that are read now. */
    private var patient = false
    private var requested by mutableStateOf<Reading?>(null)
    /** The place of the word that is read by itself, in the line that shows it. */
    private var excerpt by mutableStateOf<Pair<Reading, IntRange>?>(null)
    /** How many times each prompt started. */
    private val recited = mutableMapOf<List<Reading>, Int>()
    var active by mutableStateOf<K?>(null)
        private set
    private var syllable by mutableStateOf<Int?>(null)
    val highlight get() = syllable?.let { requested?.highlightAt(it, level) }
    var preparing by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    internal suspend fun prepare() {
        try {
            // A previous board can still be inside a native call. Its inference
            // queue must not hold up the new board's prerecorded instructions.
            if (isArm32) withContext(Dispatchers.IO) {
                val recordings = RecordedPrompts(assets)
                for (reading in prompts.distinct().sortedBy { it.cue != null }) {
                    ensureActive()
                    recordings.load(reading)?.let { clips.getValue(reading).complete(it) }
                }
            }
            synthesizeRemaining()
        } catch (e: CancellationException) {
            throw e
        } catch (e: LinkageError) {
            Log.e("Ulpan", "Could not load speech runtime", e)
        } catch (e: Exception) {
            Log.e("Ulpan", "Could not prepare offline voice", e)
        } finally {
            clips.values.forEach { it.complete(null) }
        }
    }

    private suspend fun synthesizeRemaining() = withContext(synthesis) {
        val pending = clips.keys.filterTo(linkedSetOf()) { !clips.getValue(it).isCompleted }
        if (pending.isEmpty()) return@withContext
        NoaVoice(assets).use { voice ->
            warming = voice
            try {
                while (pending.isNotEmpty()) {
                    ensureActive()
                    val reading = requested?.takeIf { it in pending } ?: pending.first()
                    val clip = try {
                        voice.synthesize(reading)
                    } catch (e: Exception) {
                        Log.e("Ulpan", "Could not generate a reading", e)
                        null
                    }
                    clips.getValue(reading).complete(clip)
                    pending.remove(reading)
                    if (requested?.let { it !in clips } == true) yield()
                }
                // The voice stays for readings that were not prepared, such as sums, because loading it again takes seconds.
                if (!isArm32) awaitCancellation()
            } finally {
                warming = null
            }
        }
    }

    /** Whether nothing is read and nothing waits to be read. */
    internal val idle get() = playback?.isActive != true

    /**
     * Reads one line for a board that answers to the voice itself. [Heard.SILENT] means that no voice was
     * heard, and [Heard.STOPPED] that something else interrupted it.
     */
    internal suspend fun narrate(reading: Reading, onSyllable: (Int) -> Unit): Heard {
        if (!soundOn) return Heard.SILENT
        stop()
        val job = scope.launch(start = CoroutineStart.LAZY) {
            speak(reading, onSyllable = onSyllable)
            requested = null
        }
        playback = job
        try {
            job.join()
        } finally {
            // The board went away in the middle of the line.
            if (job.isActive) job.cancel()
        }
        return if (job.isCancelled) Heard.STOPPED else if (failed) Heard.SILENT else Heard.WHOLE
    }

    internal fun preview(reading: Reading) = playSequence(null, listOf(reading), null)

    /** What [act] reads waits for what is read now, so that both names of a pair are heard, one after the other. */
    internal fun politely(act: () -> Unit) {
        val before = polite
        polite = true
        try {
            act()
        } finally {
            polite = before
        }
    }

    /** Something is lifted, and its name is read once for the whole drag. After a quick drag it goes on until the next one. */
    internal fun lift(reading: Reading) {
        stopPreview()
        politely { preview(reading) }
        lifted.reading = reading
        patient = true
    }

    /** What was lifted is dropped. [act] does not read its name again, and what it does read waits for the names that are read now. */
    internal fun drop(act: () -> Unit) = lifted.drop { politely(act) }

    /** The names that wait are not needed any more. */
    internal fun forget() = following.clear()

    internal fun preview(text: String) {
        if (!soundOn) return
        clips.keys.firstOrNull { it.speaker == "noa" && it.text == text }?.let { return preview(it) }
        stop()
        playback = scope.launch {
            preparing = true
            val reading = withContext(Dispatchers.IO) { answers.resolve(text) }
            if (reading == null) {
                failed = true
                preparing = false
                return@launch
            }
            speak(reading)
            requested = null
        }
    }

    private suspend fun previewClip(reading: Reading): SpeechClip? = withContext(synthesis) {
        try {
            previewClips.getOrPut(reading) {
                warming?.synthesize(reading) ?: NoaVoice(assets).use { it.synthesize(reading) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: LinkageError) {
            Log.e("Ulpan", "Could not load speech runtime", e)
            null
        } catch (e: Exception) {
            Log.e("Ulpan", "Could not read choice", e)
            null
        }
    }

    fun read(key: K?, followUp: Reading? = null, applause: Applause? = null) {
        if (applause != null) Analytics.visit.board(last = applause == Applause.GAME)
        playSequence(key, listOfNotNull(followUp), applause)
    }

    /** Commit a selection and its feedback together, even when the next board appears mid-utterance. */
    internal fun commit(lines: List<Reading>, applause: Applause? = null) {
        if (applause != null) Analytics.visit.board(last = applause == Applause.GAME)
        if (!soundOn) return
        // DragCard and Pairs are already pronouncing the item's English name and its destination.
        val previous = playback?.takeIf { polite && it.isActive }
        if (!choices.busy && previous == null) stop()
        choices.enqueue(lifted.rest(lines), applause, previous)
    }

    internal fun stopPreview() {
        if (!choices.busy) stop()
    }

    /** With [alternate], every further replay changes between regular speed and [SLOW_SPEED]. */
    internal fun readPrompt(prompt: Reading, followUps: List<Reading>, onlyIfIdle: Boolean = false, alternate: Boolean = false) {
        if (choices.busy) {
            choices.whenDone { readPrompt(prompt, followUps, onlyIfIdle, alternate) }
            return
        }
        if (onlyIfIdle && playback?.isActive == true) return
        val lines = listOf(prompt) + followUps
        val heard = if (onlyIfIdle && !alternate) 0 else recited[lines] ?: 0
        playSequence(null, lines, null, if (alternate && heard % 2 == 1) SLOW_SPEED else 1f) { recited[lines] = heard + 1 }
    }

    internal fun previewWord(line: Reading, index: Int) =
        playSequence(null, listOf(line.word(index)), null, within = line to line.words[index])

    private fun playSequence(line: K?, lines: List<Reading>, applause: Applause?, speed: Float = 1f,
                             within: Pair<Reading, IntRange>? = null, onStart: () -> Unit = {}) {
        if (!soundOn) return
        if (!polite) lifted.reading = null
        val key = line?.takeIf { name -> (readings[name] ?: name as? Reading)?.let { lifted.rest(listOf(it)).isNotEmpty() } != false }
        val followUps = lifted.rest(lines)
        if (key == null && followUps.isEmpty() && applause == null) return
        val name = key == null && applause == null
        if (choices.busy) {
            if (name && within == null) choices.enqueue(followUps)
            else choices.whenDone { playSequence(key, followUps, applause, speed, within, onStart) }
            return
        }
        val now = playback?.takeIf { it.isActive }
        if (polite && name && now != null) {
            for (reading in followUps) if (reading != requested && reading !in following) following += reading
            // An answer does not wait for whole sentences.
            patient = requested != null && requested == lifted.reading || (following + listOfNotNull(requested)).sumOf { it.syllables.size } <= 10
            return
        }
        val before = now?.takeIf { patient && !name }
        if (before == null) stop()
        patient = polite && name && followUps.sumOf { it.syllables.size } <= 10
        // Install the cancellation handler before a rapid mute can cancel this
        // waiting job. Otherwise its predecessor can keep speaking unobserved.
        playback = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                before?.join()
            } catch (e: CancellationException) {
                before?.cancel()
                throw e
            }
            // Give immediate feedback even when the player advances during a long gate name.
            if (applause == Applause.STAGE) applaud(applause)
            active = key
            excerpt = within
            // A name that was not prepared, such as a sum, is still read.
            (readings[key] ?: key as? Reading)?.let { speak(it) }
            active = null
            for (reading in followUps) speak(reading, speed, onStart = onStart)
            excerpt = null
            while (true) speak(following.removeFirstOrNull() ?: break)
            requested = null
            if (applause == Applause.GAME) applaud(applause)
        }
    }

    private suspend fun applaud(applause: Applause) {
        try {
            val pcm = withContext(Dispatchers.IO) { applause.samples(assets.readPcm("applause.pcm")) }
            gameAudio.play(SpeechClip(pcm, emptyList()), AudioAttributes.CONTENT_TYPE_SONIFICATION) {}
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Ulpan", "Could not play applause", e)
        }
    }

    fun highlightFor(prompt: Reading): IntRange? =
        excerpt?.takeIf { it.first === prompt }?.second ?: highlight.takeIf { requested === prompt }

    // In a spelling prompt each time interval belongs to one letter, even for older readers.
    internal fun letterHighlightFor(prompt: Reading): IntRange? =
        if (requested === prompt) syllable?.let { prompt.syllables[it] } else null

    private suspend fun speak(reading: Reading, speed: Float = 1f, onSyllable: (Int) -> Unit = {}, onStart: () -> Unit = {}) {
        requested = reading
        preparing = true
        val prepared = clips[reading]
        val clip = if (prepared != null) prepared.await() else previewClip(reading)
        preparing = false
        failed = clip == null
        if (clip == null) return
        try {
            gameAudio.play(clip, speed = speed) { index ->
                onStart()
                syllable = index
                index?.let(onSyllable)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Ulpan", "Could not play speech", e)
            failed = true
        }
        syllable = null
    }

    internal fun stop() {
        choices.stop()
        playback?.cancel()
        following.clear()
        patient = false
        requested = null
        excerpt = null
        active = null
        syllable = null
        preparing = false
        failed = false
    }
}

@Composable
fun <K : Any> rememberBoardReader(
    readings: Map<K, Reading>,
    prompts: List<Reading> = emptyList(),
): BoardReader<K> {
    val assets = LocalContext.current.applicationContext.assets
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    // Toggling sound must not invalidate prepared clips or leave an in-flight
    // drag holding a different reader from the question and tap handlers.
    val sound = rememberUpdatedState(LocalGameOptions.current.soundOn)
    val level = LocalGameOptions.current.difficulty
    val reader = remember(readings, prompts, assets, level) {
        BoardReader(readings, prompts, scope, assets, sound, level)
    }
    DisposableEffect(reader, lifecycle, sound.value) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) reader.stop()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            reader.stop()
        }
    }
    LaunchedEffect(reader) {
        snapshotFlow { reader.soundOn }.first { it }
        reader.prepare()
    }
    return reader
}

internal const val sampleRate = 22_050
