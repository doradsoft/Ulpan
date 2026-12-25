package com.doradsoft.ulpan.roots

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

private val whichBuilding = Reading("ב|אי|זה בנ|יין?", "be|ʔˈej|ze bin|jˈan")
private val otherBuilding = Reading("בנ|יין א|חר", "bin|jˈan ʔa|χˈeʁ")
private val everyoneHome = Reading("כו|לם ב|ב|ית!", "ku|lˈam ba|bˈa|jit")
private val WALLS = listOf(0xFFF1C27D, 0xFF9CC7E8, 0xFFF3DA8A, 0xFFE8A48A, 0xFFB9DDA0, 0xFFD3B8E8, 0xFFF6B8CB).map(::Color)
private val HIGH = listOf(0.82f, 0.96f, 0.74f, 0.9f, 0.8f, 0.98f, 0.86f)

/** A street with the seven buildings of the verb. Every verb that comes home turns on the light. */
internal class StreetRound(random: Random) : Challenge {
    val verbs = Binyan.entries.map { it to it.verbs.shuffled(random)[0] }.shuffled(random)
    override val question = whichBuilding
    override val source = "כל פועל נכנס לבניין שלו"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = Binyan.entries.map { it.reading } + verbs.map { it.second } + otherBuilding
    override val completionReading get() = everyoneHome
    override val missReading get() = otherBuilding
    override val varietyKey get() = verbs.joinToString { it.second.text }
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = home.size

    /** The verbs that are in their buildings. */
    internal var home by mutableStateOf(emptySet<Int>())
        private set
    private var wrong by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun enter(verb: Int, building: Int): Boolean? {
        if (verb in home) return null
        hint.dismiss()
        if (verbs[verb].first.ordinal != building) {
            wrong = verb
            attempt++
            return false
        }
        home = home + verb
        return if (home.size == verbs.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val hinted = if (!hint.visible) null else picked?.takeIf { it !in home } ?: verbs.indices.firstOrNull { it !in home }
        fun act(verb: Int, building: Int) {
            if (!solved) enter(verb, building)?.let(answer) ?: reader.preview(verbs[verb].second)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF39406F), Color(0xFFE79A7C))))) {
                    // Seven in a row need a wide street, and else there are two streets.
                    val rows = if (maxWidth > 620.dp) listOf(0..6) else listOf(0..3, 4..6)
                    Column(Modifier.fillMaxSize()) {
                        for (row in rows) {
                            Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.Bottom) {
                                for (i in row.reversed()) {
                                    val lit = solved || home.any { verbs[it].first.ordinal == i }
                                    val verb = verbs.first { it.first.ordinal == i }.second
                                    val binyan = Binyan.entries[i]
                                    val waiting = hinted?.let { verbs[it].first.ordinal == i } == true
                                    val said = if (lit) verb else binyan.reading
                                    Column(
                                        Modifier.weight(1f, false).widthIn(max = 130.dp).fillMaxWidth().fillMaxHeight(HIGH[i]).onGloballyPositioned { frames[i] = it.boundsInRoot() }
                                            .background(if (over == i || waiting) Color(0xFFFFC23C) else WALLS[i], RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                            .answerClick(onPreview = { reader.preview(binyan.reading) }) { picked?.takeIf { it !in home }?.let { act(it, i) } ?: reader.preview(said) }.testTag("building-$i").padding(6.dp),
                                        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                                    ) {
                                        Line(binyan.reading.text, 17.sp, Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(8.dp)).padding(vertical = 3.dp), lines = 1)
                                        val light by animateColorAsState(if (lit) Color(0xFFFFE680) else Color(0xFF4A5578), tween(600), label = "light")
                                        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(6.dp)) { repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().background(light, RoundedCornerShape(5.dp))) } }
                                        Box(Modifier.fillMaxWidth().height(38.dp).background(if (lit) Color(0xFFFFF6D0) else Color(0xFF7A5230), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)), Alignment.Center) { if (lit) Line(verb.text, 17.sp, lines = 1) }
                                    }
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(12.dp).background(Color(0xFF59636E)))
                        }
                    }
                }
                if (!solved) Hand(verbs.indices.toList(), { it !in home }, 54.dp, 4) { i, modifier ->
                    DragCard("card-$i", verbs[i].second, picked == i || hinted == i, if (wrong == i) shake.value else 0f, frames, reader, { over = it }, { act(i, it) }, {
                        picked = i
                        reader.preview(verbs[i].second)
                    }, modifier, words = true) { Line(verbs[i].second.text, 19.sp, lines = 1) }
                }
            }
        }
    }
}
