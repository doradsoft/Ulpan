package com.doradsoft.ulpan.boards

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun lightSequenceRounds(level: Difficulty, random: Random): List<Challenge> =
    listOf(LightSequenceRound(level, random))

internal enum class LightPhase { READY, SHOWING, RECALL, MISSED, FINISHED }

internal enum class LightPattern(val buttons: Int, val initialLength: Int, val flashMillis: Long) {
    LITTLE(3, 2, 600), BIG(4, 3, 450), TEEN(6, 4, 330);
    val gapMillis get() = 180L
}

/** A new identity retriggers even an identical tap and invalidates an interrupted demonstration. */
internal class LightCue(val tap: Int? = null)

internal class LightSequenceRound(private val level: Difficulty, private val random: Random) : Challenge {
    val pattern = when (level) {
        Difficulty.LITTLE -> LightPattern.LITTLE
        Difficulty.BIG -> LightPattern.BIG
        Difficulty.TEEN -> LightPattern.TEEN
        Difficulty.BABY -> error("Light sequences start at LITTLE")
    }
    private fun initial() = List(pattern.initialLength) { random.nextInt(pattern.buttons) }

    var sequence by mutableStateOf(initial())
        private set
    var phase by mutableStateOf(LightPhase.READY)
        private set
    var cue by mutableStateOf<LightCue?>(null)
        private set
    var entered by mutableIntStateOf(0)
        private set
    /** Only a complete sequence counts. Keep the last earned length after a mistake. */
    var recalled by mutableIntStateOf(0)
        private set

    override val minimumHeight = 536.dp
    override val question = Reading("זכ|רו את ס|דר ה|או|רות", "ziχ|ʁˈu ʔˈet sˈe|deʁ ha|ʔo|ʁˈot")
    override val varietyKey get() = sequence.joinToString(",")
    override var progressValue by mutableIntStateOf(0)
        private set
    override val source get() = when (phase) {
        LightPhase.READY -> "לכל אור צורה וצליל משלו"
        LightPhase.SHOWING -> "הביטו באורות וזכרו את הסדר"
        LightPhase.RECALL -> "לחצו על האורות לפי הסדר שראיתם"
        else -> "אפשר לנסות לשבור את השיא"
    }

    fun start() {
        if (phase == LightPhase.MISSED) {
            val fresh = initial().toMutableList()
            if (fresh == sequence.take(fresh.size)) fresh[0] = (fresh[0] + 1) % pattern.buttons
            sequence = fresh
        } else if (phase != LightPhase.READY) return
        recalled = 0
        progressValue++
        demonstrate()
    }

    private fun demonstrate(lastTap: Int? = null) {
        entered = 0
        phase = LightPhase.SHOWING
        cue = LightCue(lastTap)
    }

    fun replay() {
        if (phase == LightPhase.SHOWING || phase == LightPhase.RECALL) demonstrate()
    }

    fun interrupt() {
        if (phase == LightPhase.MISSED) cue = null else replay()
    }

    fun demonstrationEnded(shown: LightCue) {
        if (shown === cue && phase == LightPhase.SHOWING) phase = LightPhase.RECALL
    }

    override fun onNumber(index: Int): Boolean? {
        if (phase != LightPhase.RECALL || index !in 0 until pattern.buttons) return null
        if (sequence[entered] != index) {
            phase = LightPhase.MISSED
            cue = LightCue(index)
            return false
        }
        entered++
        if (entered == sequence.size) {
            recalled = sequence.size
            progressValue++
            sequence = sequence + random.nextInt(pattern.buttons)
            demonstrate(lastTap = index)
        } else cue = LightCue(index)
        return null
    }

    fun finish(): Boolean? {
        if (phase == LightPhase.READY || phase == LightPhase.FINISHED) return null
        phase = LightPhase.FINISHED
        cue = null
        return true
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val context = LocalContext.current.applicationContext
        val scores = remember(context) { context.getSharedPreferences("light_sequence", Context.MODE_PRIVATE) }
        var best by remember(level) { mutableIntStateOf(scores.getInt(level.name, 0)) }
        if (recalled > best) SideEffect {
            best = recalled
            scores.edit().putInt(level.name, best).apply()
        }
        val glowing = if (solved) null else playingLight(reader)
        LightBoard(this, glowing, best, solved, answer)
    }
}
