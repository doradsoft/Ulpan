package com.doradsoft.ulpan.shofar

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Three groans or nine sobs, each group as long as the תקיעה of its set. שולחן ערוך אורח חיים תק״צ, ג. */
internal enum class Blast(val reading: Reading, val count: Int, val units: Int, val color: Color, val edge: Color) {
    TEKIAH(Reading("תקי|עה", "tki|ʔˈa"), 1, 9, Color(0xFFD99319), Color(0xFFA4670A)),
    SHEVARIM(Reading("שב|רים", "ʃva|ʁˈim"), 3, 3, Color(0xFF2F93A5), Color(0xFF18626F)),
    TERUAH(Reading("תרו|עה", "tʁu|ʔˈa"), 9, 1, Color(0xFFD3603A), Color(0xFF96391A)),
}

internal enum class ShofarSet(val reading: Reading, val question: Reading, val parts: List<Blast>) {
    TASHRAT(Reading("תש|ר״ת", "taʃ|ʁˈat"), Reading("תק|עו תש|ר״ת", "tik|ʔˈu taʃ|ʁˈat"),
        listOf(Blast.TEKIAH, Blast.SHEVARIM, Blast.TERUAH, Blast.TEKIAH)),
    TASHAT(Reading("ת|ש״ת", "ta|ʃˈat"), Reading("תק|עו ת|ש״ת", "tik|ʔˈu ta|ʃˈat"),
        listOf(Blast.TEKIAH, Blast.SHEVARIM, Blast.TEKIAH)),
    TARAT(Reading("ת|ר״ת", "ta|ʁˈat"), Reading("תק|עו ת|ר״ת", "tik|ʔˈu ta|ʁˈat"),
        listOf(Blast.TEKIAH, Blast.TERUAH, Blast.TEKIAH)),
    TEKIAH(Blast.TEKIAH.reading, Reading("תק|עו תקי|עה", "tik|ʔˈu tki|ʔˈa"), listOf(Blast.TEKIAH)),
    SHEVARIM(Blast.SHEVARIM.reading, Reading("תק|עו שב|רים", "tik|ʔˈu ʃva|ʁˈim"), listOf(Blast.SHEVARIM)),
    TERUAH(Blast.TERUAH.reading, Reading("תק|עו תרו|עה", "tik|ʔˈu tʁu|ʔˈa"), listOf(Blast.TERUAH)),
}

/** GUIDED shows where every sound goes, MEMORY only names the set and ECHO plays it first. */
internal enum class ShofarMode { GUIDED, MEMORY, ECHO }

internal enum class Blown { NOTE, DONE, SHORT, EXTRA, LONG }

/** What an example has sounded after some time. */
internal class Sounded(val notes: List<List<Long>>, val sounding: Boolean, val ended: Boolean)

/** A breath ends by itself, well after the longest תקיעה that a set asks for. */
internal const val BREATH = 8000L

/** Times are in milliseconds. A sound counts by how long it was blown, and pauses are free. */
internal class ShofarRun(val set: ShofarSet, level: Difficulty) {
    val parts = set.parts
    /** The longest single sob. A groan is up to three of them. */
    val unit = when (level) {
        Difficulty.BABY -> 200L
        Difficulty.LITTLE -> 350L
        Difficulty.BIG -> 300L
        Difficulty.TEEN -> 250L
    }
    /** For toddlers a long sound ends by itself and counts. */
    val gentle = level == Difficulty.BABY
    /** The תקיעה is never shorter than everything between the two תקיעות, however it was blown. */
    val targetUnits = 9 * parts.count { it != Blast.TEKIAH }.coerceAtLeast(1)
    val target = targetUnits * unit
    var notes by mutableStateOf(parts.map { emptyList<Long>() })
        private set
    var part by mutableIntStateOf(0)
        private set
    private var started by mutableStateOf<Long?>(null)
    val blowing get() = started != null
    val done get() = part == parts.size

    fun limit(part: Int) = if (parts[part] == Blast.TEKIAH) BREATH else parts[part].units * unit
    fun held(now: Long) = started?.let { (now - it).coerceAtLeast(0) } ?: 0

    fun press(now: Long): Boolean {
        if (done || blowing) return false
        started = now
        return true
    }

    fun cancel() {
        started = null
    }

    /** While blowing. Answers once, when a sound has become too long. */
    fun tick(now: Long): Blown? {
        if (!blowing || held(now) <= limit(part)) return null
        started = null
        if (parts[part] == Blast.TEKIAH || gentle) return land(limit(part))
        // A mistake in the middle keeps the first תקיעה. שולחן ערוך הרב תק״צ, ט״ו.
        val middle = parts.indexOfFirst { it != Blast.TEKIAH }
        notes = notes.mapIndexed { i, kept -> if (i < middle) kept else emptyList() }
        part = middle
        return Blown.LONG
    }

    fun release(now: Long): Blown? {
        if (!blowing) return null
        tick(now)?.let { return it }
        val length = held(now)
        started = null
        return land(length)
    }

    private fun land(length: Long): Blown {
        val kind = parts[part]
        // Nobody has to count to exactly nine. More sobs may follow.
        if (kind == Blast.TEKIAH && length < target)
            return if (parts.getOrNull(part - 1) == Blast.TERUAH && length <= unit) Blown.EXTRA else Blown.SHORT
        if (kind == Blast.SHEVARIM && length <= unit && !gentle) return Blown.SHORT
        notes = notes.mapIndexed { i, blown -> if (i == part) blown + length else blown }
        if (notes[part].size < kind.count) return Blown.NOTE
        part++
        return if (done) Blown.DONE else Blown.NOTE
    }

    fun example(time: Long): Sounded {
        val heard = parts.map { mutableListOf<Long>() }
        var at = 0L
        parts.forEachIndexed { i, kind ->
            val length = if (kind == Blast.TEKIAH) target else kind.units * unit * 68 / 100
            repeat(kind.count) { n ->
                if (time < at) return Sounded(heard, sounding = false, ended = false)
                heard[i] += minOf(length, time - at)
                if (time < at + length) return Sounded(heard, sounding = true, ended = false)
                at += length + if (n + 1 < kind.count) kind.units * unit * 32 / 100 else 500
            }
        }
        return Sounded(heard, sounding = false, ended = time >= at)
    }
}

internal fun shofarRounds(level: Difficulty, random: Random): List<Challenge> {
    val sets = listOf(ShofarSet.TASHRAT, ShofarSet.TASHAT, ShofarSet.TARAT)
    val plan = when (level) {
        Difficulty.BABY -> (listOf(ShofarSet.TEKIAH) + listOf(ShofarSet.SHEVARIM, ShofarSet.TERUAH).shuffled(random))
            .map { it to ShofarMode.GUIDED }
        Difficulty.LITTLE -> sets.drop(1).let { short ->
            short.shuffled(random).map { it to ShofarMode.GUIDED } + (short.random(random) to ShofarMode.ECHO)
        }
        Difficulty.BIG -> sets.shuffled(random).map { it to ShofarMode.GUIDED } + (sets.random(random) to ShofarMode.ECHO)
        Difficulty.TEEN -> sets.shuffled(random).map { it to ShofarMode.MEMORY } +
            sets.shuffled(random).take(2).map { it to ShofarMode.ECHO }
    }
    return plan.mapIndexed { i, (set, mode) -> ShofarRound(set, mode, level, first = i == 0) }
}

internal class ShofarRound(
    val set: ShofarSet, val mode: ShofarMode, level: Difficulty, val first: Boolean = false,
    val clock: () -> Long = SystemClock::uptimeMillis,
) : Challenge {
    val run = ShofarRun(set, level)
    override val question = if (mode == ShofarMode.ECHO) listen else set.question
    override val readings = set.parts.map { it.reading }.distinct()
    override val completionReading get() = set.reading.takeIf { mode == ShofarMode.ECHO }
    override val source = "שולחן ערוך, אורח חיים תק״צ"
    override val varietyKey get() = "$set:$mode"
    override val minimumHeight = 440.dp
    override val progressValue get() = run.notes.sumOf { it.size }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) =
        ShofarBoard(this, solved, reader, answer)

    private companion object {
        val listen = Reading("הק|שי|בו ו|תק|עו", "hak|ʃˈi|vu ve|tik|ʔˈu")
    }
}
