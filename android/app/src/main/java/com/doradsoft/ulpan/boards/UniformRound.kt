package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/** The middle, the size and the turn of a place, in parts of the figure. */
internal data class Spot(val x: Float, val y: Float, val width: Float, val height: Float, val turn: Float)
/** The left, the top and the size of the part of the figure that is shown. */
internal data class View(val x: Float, val y: Float, val width: Float, val height: Float) {
    val ratio get() = width * 400 / (height * 440)
}
internal data class Worn(val spot: String, val art: Int)
/** The [look] describes an insignia without naming its unit. */
internal data class Insignia(val name: Reading, val look: Reading, val art: Int, val cloth: String)
/** Berets, tags or pins that are worn in the same place, over what everybody has [worn]. */
internal class InsigniaSet(val name: String, val question: Reading, val levels: Set<Int>, val spot: String, val view: String, val worn: Worn?, val units: List<Insignia>)
/** What one unit wears. The first item is the beret. */
internal class Kit(val name: Reading, val question: Reading, val cloth: String, val items: List<UniformItem>,
    /** The air force and the navy have officer ranks in their own colors. */
    val ranks: List<Int>?)
/** The [label] never names the unit. An item without a [home] belongs to nobody on the board. */
internal data class UniformItem(val label: Reading, val spot: String, val art: Int, val home: Int? = null)
internal data class Figure(val art: Int, val name: Reading? = null, val worn: Worn? = null)

private const val PEOPLE = 3

private fun <T> JSONArray.map(parse: (Int) -> T) = List(length(), parse)
private fun JSONArray.objects() = map(::getJSONObject)
private fun JSONArray.floats() = map { getDouble(it).toFloat() }
private fun <T> JSONObject.values(parse: (String) -> T) = keys().asSequence().associateWith(parse)

/** The unit on parade is this many steps after the dressed one, so it also comes back only after all the others. */
private val stride = Random.nextInt(Int.MAX_VALUE)

/** The uniforms and the insignia of the IDF or of the police. */
internal class UniformData(service: JSONObject, private val say: (String) -> Reading, private val art: (String) -> Int) {
    private val uniform = service.getJSONObject("uniform")
    private val cloth = uniform.getString("cloth")
    private val question = say(uniform.getString("question"))
    private val mixed = uniform.optString("mixed").takeIf { it.isNotEmpty() }?.let(say)
    private val spots = uniform.getJSONObject("spots").run {
        values { key -> getJSONArray(key).let { all -> all.map { i -> all.getJSONArray(i).floats().let { (x, y, w, h, turn) -> Spot(x, y, w, h, turn) } } } }
    }
    private val views = uniform.getJSONObject("views").run { values { key -> getJSONArray(key).floats().let { (x, y, w, h) -> View(x, y, w, h) } } }

    val kits = uniform.getJSONArray("kits").objects().map { kit ->
        Kit(say(kit.getString("name")), say(kit.getString("question")), kit.getString("cloth"), kit.getJSONArray("items").objects().map {
            UniformItem(say(it.getString("look")), it.getString("spot"), art(it.getString("art")))
        }, kit.optJSONArray("ranks")?.let { all -> all.map { art(all.getString(it)) } })
    }
    val sets = service.getJSONArray("insignia").objects().map { set ->
        val levels = set.getJSONArray("levels")
        InsigniaSet(set.getString("name"), say(set.getString("question")), levels.map(levels::getInt).toSet(), set.getString("spot"),
            set.getString("view"), set.optJSONObject("worn")?.let { Worn(it.getString("spot"), art(it.getString("art"))) },
            set.getJSONArray("units").objects().map {
                Insignia(say(it.getString("name")), say(it.getString("look")), art(it.getString("art")), it.optString("cloth").ifEmpty { set.getString("cloth") })
            })
    }
    /** What everybody wears, and where. What has no pictures comes from a kit. */
    private val places = uniform.getJSONArray("places").objects().map { place ->
        Triple(say(place.getString("name")), place.getString("spot"), place.optJSONArray("arts")?.let { all -> all.map { art(all.getString(it)) } })
    }

    private fun first(level: Difficulty, random: Random): Pair<InsigniaSet, Kit?> =
        sets.filter { level.ordinal in it.levels }.random(random) to kits.randomOrNull(random)

    /** The unit of the first stage, which is never the dressed one. */
    fun parade(own: Kit) = kits[(kits.indexOf(own) + 1 + stride % (kits.size - 1)) % kits.size]

    /** The set and the unit of a deal, which are the first choices of the same [random] in [deal]. */
    fun subjects(level: Difficulty, random: Random): List<String> {
        val (set, kit) = first(level, random)
        return listOfNotNull("set:${set.name}".takeIf { sets.size > 1 }, kit?.let { "kit:${it.name.text}" })
    }

    fun deal(level: Difficulty, random: Random): List<UniformRound> {
        val teen = level == Difficulty.TEEN
        val (set, own) = first(level, random)
        val others = (kits - setOfNotNull(own)).shuffled(random)
        fun faces() = (0 until PEOPLE).shuffled(random)
        fun figure(cloth: String, face: Int) = art("figure_${cloth}_$face")
        fun round(stage: UniformStage, question: Reading, view: String, figures: List<Figure>, items: List<UniformItem>) =
            UniformRound(stage, question, views.getValue(view), figures, items.shuffled(random), spots)

        val parade = own?.let(::parade)
        val all = places.mapNotNull { (label, spot, arts) ->
            ((parade?.ranks?.takeIf { spot == "rank" } ?: arts)?.random(random) ?: parade?.items?.firstOrNull { it.spot == spot }?.art)?.let { UniformItem(label, spot, it) }
        }.shuffled(random).mapIndexed { home, item -> item.copy(home = home) }
        val rounds = mutableListOf(UniformRound(UniformStage.PLACES, question, views.getValue("whole"),
            listOf(Figure(figure(parade?.cloth ?: cloth, faces().first()))), all, spots))

        if (own != null) {
            // Every distractor competes with something that the unit does wear.
            val rivals = mutableListOf<UniformItem>()
            val count = if (teen) 6 - own.items.size else 2
            while (rivals.size < count) {
                val spot = own.items[rivals.size % own.items.size].spot
                val taken = (own.items + rivals).map { it.art }
                rivals += others.flatMap { it.items }.first { it.spot == spot && it.art !in taken }
            }
            rounds += round(UniformStage.DRESS, own.question, "whole", listOf(Figure(figure(own.cloth, faces().first()))),
                own.items.map { it.copy(home = 0) } + rivals)
        }

        // Two insignia of the older players belong to nobody in the line.
        val units = set.units.shuffled(random)
        for (line in 0 until if (kits.isEmpty()) 2 else 1) {
            val turn = units.drop(line * PEOPLE) + units.take(line * PEOPLE)
            val face = faces()
            rounds += round(UniformStage.LINE, set.question, set.view,
                turn.take(PEOPLE).mapIndexed { i, unit -> Figure(figure(unit.cloth, face[i]), unit.name, set.worn) },
                turn.take(if (teen) 5 else PEOPLE).mapIndexed { i, unit -> UniformItem(unit.look, set.spot, unit.art, i.takeIf { it < PEOPLE }) })
        }

        if (teen && mixed != null) {
            // Two units with the same beret could swap it, so each beret appears once.
            val trio = others.distinctBy { it.items.first().art }.take(PEOPLE)
            val face = faces()
            rounds += round(UniformStage.MIXED, mixed, "half",
                trio.mapIndexed { i, kit -> Figure(figure(kit.cloth, face[i]), kit.name) },
                trio.flatMapIndexed { home, kit -> kit.items.take(2).map { it.copy(home = home) } })
        }
        return rounds
    }
}

/** On the first stage an item goes to its place on the uniform. Later it goes to the person who wears it. */
internal enum class UniformStage { PLACES, DRESS, LINE, MIXED }

internal class UniformRound(
    val stage: UniformStage, override val question: Reading, private val view: View, val figures: List<Figure>,
    val items: List<UniformItem>, private val spots: Map<String, List<Spot>>,
) : Challenge {
    private val places = stage == UniformStage.PLACES
    val targets = if (places) items.size else figures.size
    override val readings = figures.mapNotNull { it.name } + items.map { it.label } + if (places) placeNames.take(targets) else emptyList()
    override val varietyKey = question.text + figures.joinToString { it.name?.text.orEmpty() } + items.joinToString { it.art.toString() }
    override val hint = TimedHint(5000)
    override val foundation = places
    override val source = if (places) "גררו כל דבר למקומו על המדים, או געו בו ואז במקום" else "גררו כל דבר למי שעונד אותו, או געו בשניהם"
    override val progressValue get() = placed.size
    override fun minimumHeightFor(width: Dp) = when {
        width >= 600.dp -> 440.dp
        figures.size == 1 -> 540.dp
        else -> 470.dp
    }

    var placed by mutableStateOf(emptySet<Int>())
        private set
    private var selected by mutableIntStateOf(-1)
    private var missed by mutableIntStateOf(-1)
    private var attempt by mutableIntStateOf(0)

    fun place(card: Int, target: Int): Boolean? {
        if (card !in items.indices || card in placed || target !in 0 until targets) return null
        selected = -1
        if (items[card].home != target) {
            missed = card
            attempt++
            return false
        }
        hint.dismiss()
        missed = -1
        placed = placed + card
        return true.takeIf { items.indices.all { it in placed || items[it].home == null } }
    }

    private fun dressed(figure: Int) = items.indices.all { it in placed || items[it].home != figure }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        // The second shoulder of the ranks is the same target.
        val areas = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val help = if (hint.visible && !solved) selected.takeIf { it >= 0 && items[it].home != null }
            ?: items.indices.firstOrNull { it !in placed && items[it].home != null } else null
        fun give(card: Int, target: Int) {
            if (!solved) place(card, target % TWIN)?.let(answer)
        }
        // Small insignia need wide cards. Only the first stage has a large figure and no room for two rows.
        val columns = if (places) items.size else minOf(items.size, 3)
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Row(Modifier.weight(1f, fill = false), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                for ((i, figure) in figures.withIndex()) {
                    val done = !places && (solved || dressed(i))
                    val lit = !places && !done && over == i
                    val shape = RoundedCornerShape(18.dp)
                    val stand = Modifier.clip(shape).background(Brush.verticalGradient(sky)).border(if (lit) 4.dp else 2.dp, when {
                        lit -> amber
                        done -> Teal
                        else -> Color(0xFFC9B98F)
                    }, shape)
                    val scene: @Composable (Modifier) -> Unit = { modifier ->
                        Scene(i, figure, help, over, modifier.aspectRatio(view.ratio), areas, reader, solved, ::give)
                    }
                    if (places) scene(stand) else {
                        DisposableEffect(done) {
                            if (done) areas.remove(i)
                            onDispose { }
                        }
                        fun hear() = figure.name?.let { reader.preview(it) }
                        Column((if (figures.size > 1) Modifier.weight(1f, fill = false).widthIn(max = 260.dp) else Modifier).then(stand)
                            .onGloballyPositioned { if (done) areas.remove(i) else areas[i] = it.boundsInRoot() }
                            .testTag("uniform-figure-$i")
                            .semantics { if (figure.name == null) contentDescription = "החייל" }
                            .answerClick(onPreview = { hear() }) { if (selected >= 0 && !done) give(selected, i) else hear() },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            scene(Modifier.weight(1f, fill = false))
                            figure.name?.let {
                                ChartText(it.text, Modifier.height(50.dp).fillMaxWidth().background(Color(0xFFFFFDF6)).padding(horizontal = 4.dp), Teal)
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(items.indices.toList(), { it !in placed }, if (items.size > columns) 76.dp else 92.dp, columns) { i, modifier ->
                val item = items[i]
                DragCard("uniform-card-$i", item.label, i == selected || i == help, if (missed == i) shake.value else 0f,
                    areas, reader, { over = it?.rem(TWIN) }, { give(i, it) }, {
                        selected = if (i == selected) -1 else i
                        reader.preview(item.label)
                    }, modifier) {
                    Column(Modifier.fillMaxSize().padding(5.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        Image(painterResource(item.art), null, Modifier.weight(1f).fillMaxWidth())
                        if (places) ChartText(item.label.text, Modifier.staysOnCard().fillMaxWidth().height(34.dp))
                    }
                }
            }
        }
    }

    /** A person in uniform, cut to the [view] of the stage. */
    @Composable
    private fun Scene(
        index: Int, figure: Figure, help: Int?, over: Int?, modifier: Modifier, areas: MutableMap<Int, Rect>,
        reader: BoardReader<Reading>, solved: Boolean, give: (Int, Int) -> Unit,
    ) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.clipToBounds(), Alignment.TopStart) {
            val width = maxWidth / view.width
            val height = maxHeight / view.height
            /** The person is larger than the frame, so nothing here is measured by the frame. */
            fun Modifier.at(left: Float, top: Float, wide: Float, high: Float) = offset(width * (left - view.x), height * (top - view.y))
                .wrapContentSize(Alignment.TopStart, unbounded = true).size(width * wide, height * high)
            fun Modifier.on(spot: Spot, wide: Float = spot.width, high: Float = spot.height) =
                at(spot.x - wide / 2, spot.y - high / 2, wide, high)
            Image(painterResource(figure.art), null, Modifier.at(0f, 0f, 1f, 1f), contentScale = ContentScale.FillBounds)
            figure.worn?.let { worn -> Image(painterResource(worn.art), null, Modifier.on(spots.getValue(worn.spot).first())) }
            for ((i, item) in items.withIndex()) {
                if (item.home == null || (!places && item.home != index)) continue
                for ((side, spot) in spots.getValue(item.spot).withIndex()) key(i, side) {
                    if (i in placed) Image(painterResource(item.art), null, Modifier.on(spot).rotate(spot.turn).testTag("uniform-worn-$i"))
                    else Place(i, side, spot, help == i || (places && over == i), areas, reader, solved, give) { wide, high -> Modifier.on(spot, wide, high) }
                }
            }
        }
    }

    /** An empty place. On the first stage it takes an item, with a target that stays level and is large enough for a finger. */
    @Composable
    private fun Place(
        i: Int, side: Int, spot: Spot, lit: Boolean, areas: MutableMap<Int, Rect>, reader: BoardReader<Reading>, solved: Boolean,
        give: (Int, Int) -> Unit, on: (Float, Float) -> Modifier,
    ) {
        val shape = RoundedCornerShape(10.dp)
        Box(on(spot.width, spot.height).rotate(spot.turn).background(if (lit) Color(0x70FFD45A) else Color(0x38FFFFFF), shape)
            .border(if (lit) 4.dp else 3.5.dp, if (lit) amber else Color(0x803D3A2C), shape)
            .border(if (lit) 4.dp else 2.5.dp, if (lit) amber else Color(0xFFFFFDF4), shape))
        if (!places) return
        val target = i + side * TWIN
        DisposableEffect(target) { onDispose { areas.remove(target) } }
        fun hear() = reader.preview(placeNames[i])
        Box(on(maxOf(spot.width * .85f, .12f), maxOf(spot.height * .85f, .1f))
            .onGloballyPositioned { areas[target] = it.boundsInRoot() }
            .then(if (side == 0) Modifier.testTag("uniform-place-$i") else Modifier)
            .semantics { contentDescription = placeNames[i].text }
            .answerClick(onPreview = ::hear) { if (selected >= 0 && !solved) give(selected, target) else hear() })
    }

    private companion object {
        const val TWIN = 100
        val amber = Color(0xFFEDAB25)
        val sky = listOf(Color(0xFFE2F0F4), Color(0xFFF7F1DF), Color(0xFFE6D9B8))
    }
}
