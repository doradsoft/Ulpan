package com.doradsoft.ulpan.listening

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

/** In the sea, or quiet. */
internal const val SEA = 0
/** On dry land, or making noise. */
internal const val LAND = 1

/**
 * One call. [target] is the place where the player has to be, and [hold] is how long a call that
 * asks for no move still tempts the player. From the syllable [key] a move already counts. The next call
 * comes [rest] after a move. A [decoy] only sounds like a side, so the player stays.
 */
internal data class Call(val spoken: Reading, val target: Int, val hold: Long, val key: Int = 0, val art: String? = null,
                         val trick: Boolean = false, val rest: Long = 0, val decoy: Boolean = false)

/** All times are in milliseconds. A window of 0 waits for the player and repeats a missed call. */
internal data class Pace(val window: Long, val noise: Long = 0, val hush: Long = 0)

internal data class Calls(val calls: List<Call>, val pace: Pace, val start: Int, val source: String? = null) {
    val signature get() = calls.joinToString(" ") { it.spoken.text }
}

/** The lines of listening.json, which every platform shares. */
internal class ListeningData(
    val sides: List<Reading>, val things: List<Thing>, val lures: Lures, val seaPaces: List<SeaPace>,
    val hamanPaces: List<HamanPace>, val bait: Long, val names: List<Thing>, val verses: List<Verse>,
) {
    data class Thing(val word: Reading, val art: String, val mark: Int)
    /** The ways of the caller to confuse, each by side: words that sound like it, false starts before it, and "not" the other one. */
    class Lures(val decoys: List<List<Reading>>, val starts: List<List<Reading>>, val nots: List<Reading>)
    /** Everything but the window and the number of calls is by stage. */
    class SeaPace(val window: Long, val calls: Int, val rests: List<List<Long>>, val things: List<Int>, val tricks: List<Int>,
                  val decoys: List<Int>, val starts: List<Int>, val nots: List<Int>)
    data class HamanPace(val window: Long, val hold: Long, val noise: Long, val hush: Long)
    data class Phrase(val spoken: Reading, val kind: Int)
    data class Verse(val source: String, val levels: List<Int>, val trap: Boolean, val phrases: List<Phrase>)

    /** Everything that can be called at sea, so that a new run after a mistake is ready to be heard. */
    val seaWords get() = sides + things.map { it.word } + (lures.decoys + lures.starts).flatten() + lures.nots

    /** Sides for one run. Staying is as much an answer as jumping, but never three times in a row. */
    fun dealSides(count: Int, level: Difficulty, random: Random, least: Int = 2): List<Int> {
        if (level == Difficulty.BABY) return List(count) { it % 2 }
        while (true) {
            val sides = List(count) { random.nextInt(2) }
            val stays = sides.mapIndexed { i, side -> side == if (i > 0) sides[i - 1] else LAND }
            val total = stays.count { it }
            if (total >= least && count - total >= 3 && stays.windowed(3).none { run -> run.all { it } }) return sides
        }
    }

    /** Stage 0 to 2 of ים יבשה. The player starts every run on dry land. */
    fun dealSea(level: Difficulty, stage: Int, random: Random): Calls {
        val pace = seaPaces[level.ordinal]
        val sides = dealSides(pace.calls, level, random, maxOf(2, pace.decoys[stage] + 1))
        // A decoy sounds like the other side, where the player must not go.
        val decoys = sides.indices.filter { sides[it] == if (it > 0) sides[it - 1] else LAND }.shuffled(random).take(pace.decoys[stage])
        val free = (sides.indices - decoys.toSet()).shuffled(random).toMutableList()
        fun some(count: Int) = List(minOf(count, free.size)) { free.removeAt(0) }
        val starts = some(pace.starts[stage])
        val nots = some(pace.nots[stage])
        val named = some(pace.things[stage])
        val tricks = sides.indices.shuffled(random).take(pace.tricks[stage])
        val pools = List(2) { side -> things.filter { it.mark == side }.shuffled(random).toMutableList() }
        val sounds = lures.decoys.map { it.shuffled(random).toMutableList() }
        return Calls(sides.mapIndexed { i, side ->
            val thing = if (i in named) pools[side].removeLastOrNull() else null
            val spoken = when (i) {
                in decoys -> sounds[1 - side].removeAt(0)
                in starts -> lures.starts[side].random(random)
                in nots -> lures.nots[side]
                else -> thing?.word ?: this.sides[side]
            }
            // A move counts only once the caller really names the side.
            val key = if (i in starts || i in nots) spoken.syllables.indexOfFirst { it.first > spoken.text.lastIndexOf(' ') } else 0
            Call(spoken, side, pace.window, key, thing?.art, i in tricks, pace.rests[stage].random(random), i in decoys)
        }, Pace(pace.window), LAND)
    }

    /** Names for toddlers, and whole verses from קטנים. */
    fun dealHaman(level: Difficulty, random: Random): List<Calls> {
        val (window, hold, noise, hush) = hamanPaces[level.ordinal]
        val pace = Pace(window, noise, hush)
        fun call(spoken: Reading, kind: Int, art: String? = null) = Call(spoken, if (kind == 1) LAND else SEA,
            if (kind == 2) bait else hold, spoken.syllables.size - if (kind == 1) 2 else 0, art)
        if (level == Difficulty.BABY) {
            val haman = names.first { it.mark == 1 }
            return listOf(1, 2, 2).map { count ->
                val calls = names.filter { it.mark == 0 }.shuffled(random).map { call(it.word, 0, it.art) }.toMutableList()
                for (spot in listOf(1, 2, 3).shuffled(random).take(count).sortedDescending())
                    calls.add(spot, call(haman.word, 1, haman.art))
                Calls(calls, pace, SEA)
            }
        }
        val pool = verses.filter { level.ordinal in it.levels }.shuffled(random)
        val chosen = pool.filter { !it.trap }.take(if (level == Difficulty.TEEN) 2 else 3).toMutableList()
        // One verse sounds like המן and never names him.
        pool.firstOrNull { it.trap }?.let { chosen.add(1 + random.nextInt(2), it) }
        return chosen.map { verse -> Calls(verse.phrases.map { call(it.spoken, it.kind) }, pace, SEA, verse.source) }
    }

    companion object {
        private fun <T> JSONArray.items(read: (JSONArray, Int) -> T) = List(length()) { read(this, it) }
        private fun JSONArray.objects() = items(JSONArray::getJSONObject)
        private fun JSONArray.numbers() = items(JSONArray::getInt)
        private fun JSONArray.readings() = items(JSONArray::getJSONArray).map { it.reading() }
        private fun JSONArray.reading() = Reading(getString(0), getString(1))

        fun parse(text: String): ListeningData {
            val root = JSONObject(text)
            val sea = root.getJSONObject("sea")
            val haman = root.getJSONObject("haman")
            return ListeningData(
                sea.getJSONArray("sides").readings(),
                sea.getJSONArray("things").objects().map { Thing(it.getJSONArray("word").reading(), it.getString("art"), it.getInt("side")) },
                Lures(sea.getJSONArray("decoys").items(JSONArray::getJSONArray).map { it.readings() },
                    sea.getJSONArray("starts").items(JSONArray::getJSONArray).map { it.readings() }, sea.getJSONArray("nots").readings()),
                sea.getJSONArray("paces").objects().map {
                    fun stages(name: String) = it.getJSONArray(name).numbers()
                    SeaPace(it.getLong("window"), it.getInt("calls"),
                        it.getJSONArray("rests").items(JSONArray::getJSONArray).map { rests -> rests.items(JSONArray::getLong) },
                        stages("things"), stages("tricks"), stages("decoys"), stages("starts"), stages("nots"))
                },
                haman.getJSONArray("paces").objects().map {
                    HamanPace(it.getLong("window"), it.getLong("hold"), it.getLong("noise"), it.getLong("hush"))
                },
                haman.getLong("bait"),
                haman.getJSONArray("names").objects().map {
                    Thing(it.getJSONArray("word").reading(), it.getString("art"), if (it.optBoolean("haman")) 1 else 0)
                },
                haman.getJSONArray("verses").objects().map { verse ->
                    Verse(verse.getString("source"), verse.getJSONArray("levels").numbers(), verse.optBoolean("trap"),
                        verse.getJSONArray("phrases").items(JSONArray::getJSONArray).map { Phrase(it.reading(), it.getInt(2)) })
                },
            )
        }
    }
}

internal enum class CallPhase { READY, LISTEN, OPEN, REACT, NOISE, HUSH, REST, MISSED, DONE }

/**
 * One run of calls. Each call names the place where the player has to be, and the first mistake
 * sends the run back to its beginning. Shared by ים יבשה and רעשן במגילה.
 */
internal class CallRun(first: Calls) {
    var round by mutableStateOf(first)
        private set
    var phase by mutableStateOf(CallPhase.READY)
        private set
    var index by mutableIntStateOf(0)
        private set
    var place by mutableIntStateOf(first.start)
        private set
    /** Changes whenever a call has to be heard again. */
    var attempt by mutableIntStateOf(0)
        private set
    private var left = 0L
    private var quiet = 0L
    private var before = first.start
    private var moved = false

    val call get() = round.calls[index]
    private val patient get() = round.pace.window == 0L
    /** In ים יבשה the player stays in the place of the last call. A noise always ends. */
    private val staying get() = round.pace.noise == 0L

    fun start(next: Calls = round) {
        round = next
        index = 0
        if (staying) place = next.start
        listen()
    }

    private fun listen() {
        phase = CallPhase.LISTEN
        moved = false
        before = if (staying) place else SEA
        attempt++
    }

    /** A call that was cut in the middle is heard again from its start. */
    fun rewind() {
        if (phase != CallPhase.LISTEN && phase != CallPhase.OPEN) return
        phase = CallPhase.LISTEN
        moved = false
        if (staying) place = before
    }

    /** The word that asks for a move began. */
    fun open() {
        if (phase == CallPhase.LISTEN && call.target != before) phase = CallPhase.OPEN
    }

    /** The whole call was heard. */
    fun spoken() {
        if (phase != CallPhase.LISTEN && phase != CallPhase.OPEN) return
        if (moved) return pass()
        phase = CallPhase.REACT
        left = if (call.target == before) call.hold else round.pace.window
    }

    fun move(to: Int) {
        if (to == place) return
        place = to
        when (phase) {
            CallPhase.LISTEN, CallPhase.REST -> phase = CallPhase.MISSED
            CallPhase.OPEN, CallPhase.REACT -> if (to == call.target && to != before) {
                moved = true
                if (phase == CallPhase.REACT) pass()
            } else if (staying || to == LAND) phase = CallPhase.MISSED
            else -> Unit
        }
    }

    /** After a mistake. Toddlers hear the same call again, and everyone else goes back to the start. */
    fun retry(next: Calls = round) {
        if (phase != CallPhase.MISSED) return
        if (!patient) return start(next)
        if (staying) place = before
        listen()
    }

    private fun pass() {
        phase = if (staying) CallPhase.REST else CallPhase.NOISE
        left = if (staying) call.rest else round.pace.noise
    }

    private fun next() {
        if (index == round.calls.lastIndex) {
            phase = CallPhase.DONE
            return
        }
        index++
        listen()
    }

    fun tick(millis: Long) {
        when (phase) {
            CallPhase.REACT, CallPhase.NOISE, CallPhase.HUSH, CallPhase.REST -> left -= millis
            else -> return
        }
        if (phase == CallPhase.HUSH) {
            quiet = if (place == LAND) 0 else quiet + millis
            if (quiet >= QUIET) next()
            else if (round.pace.hush > 0 && left <= 0 && place == LAND) phase = CallPhase.MISSED
        } else if (left > 0) return
        else when (phase) {
            CallPhase.NOISE -> {
                phase = CallPhase.HUSH
                left = round.pace.hush
                quiet = 0
            }
            CallPhase.REST -> next()
            else -> if (call.target == before) next() else if (!patient) phase = CallPhase.MISSED
        }
    }

    private companion object { const val QUIET = 400L }
}

/** Turns shakes, swings and taps into noise that lasts as long as they do. */
internal class Rattle {
    private var last = Long.MIN_VALUE / 2
    private var until = Long.MIN_VALUE / 2
    private val ways = arrayOfNulls<Pair<Float, Float>>(2)

    /** One change of direction. A single one may be an accident. */
    fun pulse(now: Long) {
        if (now - last < 450) until = now + 420
        last = now
    }

    /** A tap or a key. */
    fun burst(now: Long) {
        until = maxOf(until, now + 800)
    }

    /** Follows a pointer along one [axis], and counts every turn of at least [least]. */
    fun follow(axis: Int, at: Float, least: Float, now: Long) {
        val (from, way) = ways[axis] ?: return Unit.also { ways[axis] = at to 0f }
        val step = at - from
        if (way * step > 0) ways[axis] = at to way
        else if (abs(step) >= least) {
            if (way != 0f) pulse(now)
            ways[axis] = at to sign(step)
        }
    }

    fun lift() = ways.fill(null)

    fun on(now: Long) = now < until
}
