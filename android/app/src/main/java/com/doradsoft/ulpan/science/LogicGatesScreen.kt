package com.doradsoft.ulpan.science

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.readAlong

@Composable
internal fun LogicGatesScreen(home: () -> Unit, level: Difficulty) {
    ChallengeRounds(Game.LOGIC_GATES, home, level) { age, random -> logicDeal(age, random).map(::LogicRound) }
}

internal class LogicRound(val puzzle: LogicExercise) : Challenge {
    override val hint = TimedHint(4200)
    override val minimumHeight = 482.dp
    override val question = when {
        puzzle.target.size == 2 -> Reading("כוו|נו את ה|נו|רות ל|פי ה|י|ע|דים",
            "kav|nˈu ʔˈet ha|no|ʁˈot le|fˈi ha|je|ʔa|dˈim")
        puzzle.target.first() -> Reading("איך מד|לי|קים את ה|נו|רה?", "ʔˈejχ mad|li|kˈim ʔˈet ha|no|ʁˈa")
        else -> Reading("איך מ|כ|בים את ה|נו|רה?", "ʔˈejχ me|χa|bˈim ʔˈet ha|no|ʁˈa")
    }
    override val readings = puzzle.circuit.gates.map { it.rule }
    override val source = "לחצו על המתגים · נורה דולקת מסמנת 1"

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var bits by rememberSaveable { mutableIntStateOf(puzzle.start) }
        val marked = if (hint.visible) puzzle.hint(bits) else null
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                CircuitBoard(puzzle, bits, marked, solved, Modifier.fillMaxWidth().weight(1f),
                    speak = { reader.read(it.rule) }, preview = { reader.preview(it) }) { input ->
                    hint.dismiss()
                    bits = bits xor (1 shl input)
                    if (puzzle.solved(bits)) answer(true)
                }
            }
            for (gate in puzzle.circuit.gates) {
                Row(Modifier.fillMaxWidth().height(50.dp).background(Color(0xFFEDE9FF), RoundedCornerShape(13.dp))
                    .clickable(role = Role.Button) { reader.read(gate.rule) }.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BitLabel(gate.name, Modifier.size(60.dp, 32.dp).background(Violet, RoundedCornerShape(10.dp)),
                        Color.White)
                    ReadAlongText(readAlong(gate.rule.text, reader.highlightFor(gate.rule)), Modifier.weight(1f),
                        autoSize = TextAutoSize.StepBased(10.sp, 19.sp, .5.sp), maxLines = 2,
                        style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, color = Ink))
                }
            }
        }
    }
}

private val Violet = Color(0xFF504487)
private val Gold = Color(0xFFFFC341)
private val Low = Color(0xFF7688A1)
private fun bit(on: Boolean) = if (on) "1" else "0"

@Composable
private fun BitLabel(value: String, modifier: Modifier, ink: Color, max: Int = 17) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(value, style = TextStyle(color = ink, fontFamily = Body,
            fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center), maxLines = 1,
            autoSize = TextAutoSize.StepBased(8.sp, max.sp, .5.sp))
    }
}

@Composable
private fun CircuitBoard(
    puzzle: LogicExercise, bits: Int, marked: Int?, solved: Boolean, modifier: Modifier,
    speak: (LogicGate) -> Unit, preview: (String) -> Unit, change: (Int) -> Unit,
) {
    val circuit = puzzle.circuit
    val lit = circuit.lamps(bits)
    val cascade = circuit.second != null
    val shape = RoundedCornerShape(22.dp)
    BoxWithConstraints(modifier.background(Color(0xFFF3F8FF), shape).border(1.dp, Color(0xFFC2D7ED), shape)) {
        val w = maxWidth.value
        val h = maxHeight.value
        val side = minOf(w * (if (cascade) .18f else .31f), h * .46f, 148f)
        val lampSize = minOf(side, w * (if (cascade) .168f else .23f))
        val inputs = when (circuit.switches) {
            3 -> listOf(.17f, .50f, .83f)
            2 -> listOf(.27f, .73f)
            else -> listOf(.48f)
        }.map { Offset(w * (if (cascade) .105f else .145f), h * it) }
        val gates = if (cascade) listOf(Offset(w * .325f, h * .335f), Offset(w * .71f, h * .60f))
            else listOf(Offset(w * .5f, h * .48f))
        val lamps = gates.mapIndexed { i, p -> Offset(w * (if (!cascade) .85f else if (i == 0) .515f else .91f), p.y) }
        fun at(p: Offset, width: Float, height: Float) = Modifier
            .offset((p.x - width / 2).dp, (p.y - height / 2).dp).size(width.dp, height.dp)

        Canvas(Modifier.fillMaxSize()) {
            for (x in 1..(w / 20).toInt()) for (y in 1..(h / 20).toInt()) {
                if (x * 20 < w - 10 && y * 20 < h - 10)
                    drawCircle(Color(0xFFD2E1F2), 1.dp.toPx(), Offset(x * 20f, y * 20f) * density)
            }
            fun wire(from: Offset, to: Offset, on: Boolean) {
                val bend = (from.x + to.x) / 2
                val path = Path().apply {
                    moveTo(from.x * density, from.y * density)
                    lineTo(bend * density, from.y * density)
                    lineTo(bend * density, to.y * density)
                    lineTo(to.x * density, to.y * density)
                }
                drawPath(path, if (on) Color(0xFFE78A0A) else Low, style = Stroke(
                    (if (on) 5.dp else 3.dp).toPx(), join = StrokeJoin.Round))
            }
            val delta = Offset(0f, side * .17f)
            wire(inputs[0], if (inputs.size == 1) gates[0] else gates[0] - delta, bits and 1 != 0)
            if (inputs.size > 1) wire(inputs[1], gates[0] + delta, bits and 2 != 0)
            if (cascade) {
                wire(lamps[0], gates[1] - delta, lit[0])
                wire(inputs[2], gates[1] + delta, bits and 4 != 0)
            }
            for (i in gates.indices) wire(gates[i], lamps[i], lit[i])
        }
        val buttonWidth = minOf(w * (if (cascade) .175f else .22f), 108f)
        val buttonHeight = minOf(h * .28f, 62f, buttonWidth * .9f)
        for ((i, p) in inputs.withIndex()) {
            val on = bits and (1 shl i) != 0
            val label = ('A' + i).toString()
            val pin = minOf(buttonHeight - 8, buttonWidth * .48f).dp
            Row(at(p, buttonWidth, buttonHeight).testTag("logic-switch-$i")
                .background(if (on) Teal else Violet, CircleShape)
                .border(if (marked == i) 4.dp else 1.dp, if (marked == i) Gold else Ink, CircleShape)
                .answerClick(enabled = !solved, role = Role.Switch,
                    onPreview = { preview("$label ${bit(on)}") }) { change(i) }
                .semantics {
                    toggleableState = ToggleableState(on)
                    contentDescription = "מתג $label"
                    stateDescription = bit(on) + if (marked == i) ", רמז" else ""
                }.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BitLabel(label, Modifier.weight(1f), Color.White, 21)
                BitLabel(bit(on), Modifier.size(pin).background(if (on) Gold else Color.White, CircleShape), Ink, 22)
            }
        }
        for ((i, gate) in circuit.gates.withIndex()) {
            val p = gates[i]
            Image(painterResource(gate.art), gate.name, at(p, side, side).testTag("logic-gate-$i")
                .clickable(role = Role.Button, onClickLabel = "הסבר על השער") { speak(gate) })
            BitLabel(gate.name, at(p + Offset(0f, side * .46f + 10), side, 21f), Violet)
            val lamp = lamps[i]
            val target = bit(puzzle.target[i])
            val ok = lit[i] == puzzle.target[i]
            Image(painterResource(if (lit[i]) R.drawable.logic_on else R.drawable.logic_off),
                "פלט ${gate.name} · ${bit(lit[i])} · יעד $target", at(lamp, lampSize, lampSize)
                    .testTag("logic-lamp-$i").semantics { liveRegion = LiveRegionMode.Polite })
            BitLabel(bit(lit[i]), at(lamp - Offset(0f, lampSize * .06f), lampSize * .36f, lampSize * .45f), Ink, 30)
            BitLabel("יעד $target", at(lamp + Offset(0f, lampSize * .5f + 14), minOf(w * .17f, 88f), 24f)
                .background(if (ok) Teal else Violet, CircleShape).padding(horizontal = 4.dp), Color.White)
        }
    }
}
