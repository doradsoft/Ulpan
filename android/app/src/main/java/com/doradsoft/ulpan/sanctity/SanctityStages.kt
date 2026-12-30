package com.doradsoft.ulpan.sanctity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import com.doradsoft.ulpan.temple.MountView
import com.doradsoft.ulpan.temple.rememberMountStations
import kotlin.math.abs
import kotlin.random.Random

internal enum class SanctityStage { TOUR, MAP }

private fun mapStations(count: Int, random: Random): List<Int> {
    val sample = listOf((0..2).random(random), (3..6).random(random), (7..9).random(random))
    return (sample + (degrees.indices - sample).shuffled(random).take(count - sample.size)).shuffled(random)
}

internal class SanctityRound(val stage: SanctityStage, val level: Difficulty, random: Random) : Challenge {
    private val tour = stage == SanctityStage.TOUR
    private val tag = if (tour) "sanctity-tour" else "sanctity-map"
    private val count = if (tour) level.ordinal.coerceAtLeast(1) * 2 else 4
    val stations = if (tour) degrees.indices.toList() else mapStations(level.ordinal + 3, random)
    val options = stations.map { station ->
        val (nearby, further) = (degrees.indices - station).shuffled(random).partition { abs(it - station) <= 3 }
        ((nearby + further).take(count - 1) + station).shuffled(random)
    }
    // The whole route is open from the start. Station three is the Temple Mount.
    var index by mutableIntStateOf(if (tour) 2 else 0)
        private set
    val target get() = stations[index]
    var completed by mutableStateOf(emptySet<Int>())
        private set
    var miss by mutableStateOf<Int?>(null)
        private set
    private val identified get() = target in completed

    override val question = if (tour)
        Reading("אי|זו דר|גת ק|דו|שה רו|אים ב|ת|מו|נה?", "ʔˈej|zo daʁ|ɡˈat ke|du|ʃˈa ʁo|ʔˈim ba|te|mu|nˈa")
    else Reading("אי|זו דר|גת ק|דו|שה מ|סו|מ|נת ב|מ|פה?", "ʔˈej|zo daʁ|ɡˈat ke|du|ʃˈa me|su|mˈe|net ba|ma|pˈa")
    override val readings = degrees
    override val completionReading get() = degrees[target]
    override val missReading get() = miss?.let { degrees[it] }
    override val source get() = (if (tour) "זיהיתם ${completed.size} מתוך ${stations.size}\n" else "") +
        "כלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב"
    override val hint = TimedHint(4200)
    override val foundation = tour
    override val boardWidth = 1280.dp
    override fun minimumHeightFor(width: Dp): Dp = when {
        width >= 720.dp -> 490.dp
        tour && level == Difficulty.TEEN -> 660.dp
        else -> 610.dp
    }
    override val varietyKey = if (tour) "$stage:${options[index]}" else "$stage:$stations:$options"
    override val progressValue get() = completed.size * stations.size + index
    override val onEnter get() = if (tour && identified) ::advance else null

    fun jump(to: Int) {
        if (!tour || to == index || to !in stations.indices) return
        hint.dismiss()
        miss = null
        index = to
    }

    fun advance() {
        if (!identified) return
        val next = stations.indices.map { (index + 1 + it) % stations.size }
            .firstOrNull { stations[it] !in completed } ?: return
        jump(next)
    }

    // Only the final identification completes the Challenge. Reviews and retries cannot count twice.
    override fun onNumber(index: Int): Boolean? {
        val chosen = options[this.index].getOrNull(index) ?: return null
        if (identified) return null
        hint.dismiss()
        if (chosen != target) {
            miss = chosen
            return false
        }
        miss = null
        completed = completed + target
        if (completed.size == stations.size) return true
        if (!tour) this.index++
        return null
    }

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? {
        val chosen = options[this.index].getOrNull(index) ?: return null
        if (identified && chosen != target) return null
        val result = onNumber(index)
        if (result == null) reader.read(degrees[chosen])
        return result
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        // ChallengeRounds restores the deal from its seed. Keep the visitor's position within that deal.
        rememberSaveable(saver = Saver<SanctityRound, IntArray>(
            save = { intArrayOf(it.index, it.miss ?: -1, *it.completed.toIntArray()) },
            restore = { saved ->
                index = saved[0]
                miss = saved[1].takeIf { it >= 0 }
                completed = saved.drop(2).toSet()
                this
            },
        )) { this }
        val station = rememberMountStations()[target]
        var previous by remember { mutableIntStateOf(index) }
        LaunchedEffect(index) {
            if (tour && previous != index) {
                previous = index
                if (identified) reader.read(degrees[target]) else reader.read(null, question)
            }
        }
        val drop = remember { mutableStateMapOf<Unit, Rect>() }
        var hovered by remember(target) { mutableStateOf(false) }
        Column(Modifier.fillMaxSize().testTag(tag), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            if (tour) {
                StepButtons(index, stations.size, completed, onStep = ::jump, label = "תחנה")
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("תחנה ${index + 1} מתוך ${stations.size}",
                        Modifier.testTag("$tag-progress").semantics { liveRegion = LiveRegionMode.Polite },
                        color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (level == Difficulty.LITTLE || hint.visible || solved) {
                        Text("דרגה ${target + 1} מתוך 10", color = Ink, fontFamily = Body,
                            fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }
            }
            val view = @Composable { modifier: Modifier ->
                MountView(station, modifier, planOnly = !tour, hovered = hovered,
                    pictureModifier = Modifier.onGloballyPositioned { drop[Unit] = it.boundsInRoot() })
            }
            val controls = @Composable { modifier: Modifier ->
                Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                    if (tour) {
                        BasicText(station.clue,
                            Modifier.fillMaxWidth().height(52.dp).wrapContentHeight().padding(horizontal = 4.dp)
                                .testTag("$tag-clue").semantics { liveRegion = LiveRegionMode.Polite },
                            maxLines = 2, autoSize = TextAutoSize.StepBased(12.sp, 20.sp),
                            style = TextStyle(color = Ink, fontFamily = Body,
                                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold))
                    }
                    if (identified) {
                        Text("✓  ${degrees[target].text}", Modifier.fillMaxWidth()
                            .background(Color(0xFFCCF1DF), RoundedCornerShape(18.dp))
                            .answerClick(onPreview = { reader.read(degrees[target]) }) { reader.read(degrees[target]) }
                            .padding(8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                            fontFamily = Body, color = Ink, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, fontSize = 21.sp)
                        Text(station.source, color = Teal, fontFamily = Body, fontSize = 16.sp,
                            textAlign = TextAlign.Center)
                        if (!solved) ActionButton("לתחנה הבאה", ::advance)
                    } else key(target) {
                        Names(reader, drop, hover = { hovered = it }) { slot ->
                            onNumber(slot, reader)?.let(answer)
                        }
                    }
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                if (maxWidth >= 696.dp) {
                    val panel = (maxWidth * .38f).coerceIn(304.dp, 420.dp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        view(Modifier.weight(1f))
                        controls(Modifier.width(panel))
                    }
                } else {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        view(Modifier.fillMaxWidth().weight(1f, fill = false))
                        controls(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }

    @Composable
    private fun Names(
        reader: BoardReader<Reading>, drop: Map<Unit, Rect>, hover: (Boolean) -> Unit, choose: (Int) -> Unit,
    ) {
        for (row in options[index].indices.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (slot in row) {
                    val name = options[index][slot]
                    val reading = degrees[name]
                    DragCard("$tag-choice-$slot", reading, hint.visible && name == target, 0f, drop,
                        reader, hover = { hover(it != null) }, onDrop = { choose(slot) }, onTap = { choose(slot) },
                        modifier = Modifier.weight(1f).height(50.dp), words = true,
                        paper = if (miss == name) Color(0xFFFFD7CD) else Color.White) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text((slot + 1).toString(), Modifier.size(24.dp).background(Paper, CircleShape)
                                .clearAndSetSemantics {}, color = Teal, textAlign = TextAlign.Center,
                                fontSize = 16.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
                            ReadAlongText(readAlong(reading.text, reader.highlightFor(reading)), Modifier.weight(1f),
                                maxLines = 2, autoSize = TextAutoSize.StepBased(11.sp, 20.sp),
                                style = TextStyle(color = if (miss == name) Color(0xFF9B341A) else Ink,
                                    fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                        }
                    }
                }
            }
        }
    }
}
