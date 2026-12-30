package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.speech.AnswerReadings
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import org.json.JSONObject
import kotlin.random.Random

internal data class Equipment(val name: String, val icon: String, val shelf: String)
internal data class RankTrack(val name: String, val ranks: List<Pair<String, String>>)
/** A [look] describes an insignia of a unit without naming the unit. */
internal data class ServiceItem(val name: Reading, val look: Reading?, val art: Int)
/** Where a figure wears an insignia, as fractions of the square picture. */
internal data class Wear(val figure: Int, val x: Float, val y: Float, val size: Float)
internal class InsigniaSet(val name: String, val question: Reading, val levels: Set<Int>, val wear: Wear, val units: List<ServiceItem>)

/** The insignia, rank and supply pools are scoped to one organization before shuffling. */
internal class ServiceData(private val data: JSONObject, private val voice: AnswerReadings) {
    private fun <T> entries(key: String, parse: (JSONObject) -> T): List<T> {
        val array = data.getJSONArray(key)
        return List(array.length()) { parse(array.getJSONObject(it)) }
    }

    fun equipment() = entries("equipment") {
        Equipment(it.getString("name"), it.getString("icon"), it.getString("shelf"))
    }

    /** The ranks of each track run from the lowest to the highest. */
    fun tracks() = entries("tracks") { track ->
        val ranks = track.getJSONArray("ranks")
        RankTrack(track.getString("name"), List(ranks.length()) { i ->
            ranks.getJSONObject(i).let { it.getString("name") to it.getString("art") }
        })
    }

    private fun say(text: String) = checkNotNull(voice.resolve(text)) { text }

    /** Berets, tags or pins that are worn in the same place. */
    fun insignia(art: (String) -> Int) = entries("insignia") { set ->
        val levels = set.getJSONArray("levels")
        val units = set.getJSONArray("units")
        val wear = set.getJSONObject("wear")
        fun part(key: String) = wear.getDouble(key).toFloat()
        InsigniaSet(set.getString("name"), say(set.getString("question")), List(levels.length(), levels::getInt).toSet(),
            Wear(art(wear.getString("figure")), part("x"), part("y"), part("size")),
            List(units.length()) { i ->
                units.getJSONObject(i).let { ServiceItem(say(it.getString("name")), say(it.getString("look")), art(it.getString("art"))) }
            })
    }

    private val trackNames by lazy { tracks().map { it.name } }
    private val setNames by lazy {
        entries("insignia") { set ->
            val levels = set.getJSONArray("levels")
            set.getString("name") to List(levels.length(), levels::getInt)
        }
    }

    /** The track or the set of insignia of a deal. It is the first choice of the same [random] in [deal]. */
    fun group(game: Game, level: Difficulty, random: Random): String =
        if (game.name.endsWith("_UNITS")) setNames.filter { level.ordinal in it.second }.random(random).first
        else trackNames.random(random)

    fun deal(game: Game, level: Difficulty, random: Random, art: (String) -> Int): ServiceRound {
        val advanced = level == Difficulty.TEEN
        val group = group(game, level, random)
        if (game.name.endsWith("_UNITS")) {
            val set = insignia(art).first { it.name == group }
            // Two insignia of the older players belong to nobody on the board.
            val drawn = set.units.shuffled(random).take(if (advanced) 5 else 3)
            return ServiceRound(set.question, set.name, drawn, false, set.wear, random)
        }
        val track = tracks().first { it.name == group }
        // Only the numbered staircase uses the official order of the track.
        val items = track.ranks.indices.shuffled(random).take(3).let { if (advanced) it.sorted() else it }
            .map { track.ranks[it].let { (name, badge) -> ServiceItem(say(name), null, art(badge)) } }
        val prompt = if (advanced) "סדרו את הדרגות מהנמוכה לגבוהה" else "התאימו לכל סמל את שם הדרגה"
        return ServiceRound(say(prompt), track.name, items, advanced, null, random)
    }
}

@Composable
internal fun ServiceScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val data = remember(assets, game) {
        fun read(name: String) = assets.open(name).bufferedReader().use { it.readText() }
        ServiceData(JSONObject(read("services.json")).getJSONObject(game.subcategories.single().name), AnswerReadings(::read))
    }
    if (game.name.endsWith("_DEPOT")) {
        WarehouseScreen(home, level, game, remember(data) { data.equipment() })
    } else {
        val context = LocalContext.current
        // Both levels share the cycle, so a track or a set comes back after all the others.
        ChallengeRounds(game, home, level, { age, random -> listOf(data.group(game, age, random)) }) { age, random ->
            listOf(data.deal(game, age, random) { name ->
                context.resources.getIdentifier(name, "drawable", context.packageName).also { check(it != 0) { name } }
            })
        }
    }
}

internal class ServiceRound(
    override val question: Reading, val header: String, val pieces: List<ServiceItem>,
    val ordering: Boolean, val wear: Wear?, random: Random,
) : Challenge {
    /** The first three pieces have a place on the board. The others are left over. */
    val items = pieces.take(3)
    val cards = pieces.indices.shuffled(random)
    override val readings = items.map { it.name } + pieces.mapNotNull { it.look }
    override val varietyKey = items.joinToString { it.name.text } + cards
    override val hint = TimedHint(5000)
    override val minimumHeight = 475.dp
    override val source = if (ordering) "מתחילים בדרגה הנמוכה ביותר" else "גררו כרטיס או לחצו על שני החלקים"
    override val progressValue get() = placed.size
    var placed by mutableStateOf(emptySet<Int>())
        private set
    private var selected by mutableIntStateOf(-1)
    private var missed by mutableIntStateOf(-1)
    private var attempt by mutableIntStateOf(0)

    fun place(card: Int, target: Int): Boolean? {
        if (card !in pieces.indices || target !in items.indices || target in placed || card in placed) return null
        selected = -1
        if (card != target) {
            missed = card
            attempt++
            return false
        }
        placed = placed + card
        return true.takeIf { placed.size == items.size }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val help = if (hint.visible) items.indices.firstOrNull { it !in placed } else null
        fun give(card: Int, target: Int) {
            if (!solved) place(card, target)?.let(answer)
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            ChartText(header, Modifier.answerClick(onPreview = { reader.preview(header) }) { reader.preview(header) }
                .height(32.dp).background(Teal, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp), Color.White)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((i, item) in items.withIndex()) {
                    val done = solved || i in placed
                    val lit = !done && (i == over || i == help)
                    val shape = RoundedCornerShape(14.dp)
                    fun hear() {
                        when {
                            done || wear != null -> reader.preview(item.name)
                            ordering -> reader.preview("${i + 1}")
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.fillMaxSize().onGloballyPositioned { places[i] = it.boundsInRoot() }
                            .background(if (done) Color(0xFFD9F4E8) else Color.White, shape)
                            .border(if (lit) 4.dp else 2.dp, if (lit) Color(0xFFEDAB25) else Teal, shape)
                            .testTag("service-slot-$i")
                            .answerClick(onPreview = ::hear) { if (selected >= 0 && !done) give(selected, i) else hear() }
                            .padding(5.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                            if (ordering) ChartText("${i + 1}", Modifier.height(30.dp), Teal)
                            if (wear != null) Figure(wear, item.art.takeIf { done }, Modifier.fillMaxWidth().weight(1f))
                            else if (!ordering || done) Image(painterResource(item.art), null, Modifier.fillMaxWidth().weight(1f))
                            else Spacer(Modifier.weight(1f))
                            ChartText(if (done || wear != null) item.name.text else "?", Modifier.height(58.dp).fillMaxWidth()
                                .background(if (done) Color.Transparent else Color(0xFFF6F0E0), shape), Teal)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (!solved) Hand(cards, { it !in placed }, if (ordering) 128.dp else 88.dp, cards.size) { i, modifier ->
                val item = pieces[i]
                val spoken = item.look ?: item.name
                DragCard("service-card-$i", spoken, i == selected || i == help, if (missed == i) shake.value else 0f,
                    places, reader, { over = it }, { give(i, it) }, {
                        selected = if (i == selected) -1 else i
                        reader.preview(spoken)
                    }, modifier, words = wear == null) {
                    if (wear != null) Image(painterResource(item.art), null, Modifier.fillMaxSize().padding(4.dp))
                    else Column(Modifier.fillMaxSize().padding(6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        if (ordering) Image(painterResource(item.art), null, Modifier.weight(1f))
                        ChartText(item.name.text, Modifier.fillMaxWidth().heightIn(max = 56.dp))
                    }
                }
            }
        }
    }
}

/** A person who wears the [insignia] once it was given to them. */
@Composable
private fun Figure(wear: Wear, insignia: Int?, modifier: Modifier) = Box(modifier, Alignment.Center) {
    Box(Modifier.aspectRatio(1f)) {
        Image(painterResource(wear.figure), null, Modifier.fillMaxSize())
        fun bias(at: Float) = (at - .5f) * 2 / (1 - wear.size)
        if (insignia != null) Image(painterResource(insignia), null,
            Modifier.fillMaxSize(wear.size).align(BiasAlignment(bias(wear.x), bias(wear.y))))
    }
}

@Composable
private fun ChartText(text: String, modifier: Modifier, ink: Color = Ink) = Box(modifier, Alignment.Center) {
    BasicText(text, maxLines = 4, autoSize = TextAutoSize.StepBased(10.sp, 21.sp, .5.sp),
        style = TextStyle(color = ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}
