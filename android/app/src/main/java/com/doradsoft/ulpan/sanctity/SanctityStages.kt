package com.doradsoft.ulpan.sanctity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.random.Random

private fun pickSanctityZones(count: Int, random: Random): List<Int> {
    val outer = (0..2).random(random)
    val middle = (3..6).random(random)
    val inner = (7..9).random(random)
    val rest = (degrees.indices - setOf(outer, middle, inner)).shuffled(random).take(count - 3)
    return (listOf(outer, middle, inner) + rest).shuffled(random)
}

private fun sanctityChoices(correctIndex: Int, random: Random): List<Int> {
    val nearby = degrees.indices.filter { it != correctIndex && kotlin.math.abs(it - correctIndex) <= 3 }.shuffled(random)
    val others = degrees.indices.filter { it != correctIndex && it !in nearby }.shuffled(random)
    return (listOf(correctIndex) + (nearby + others).take(3)).shuffled(random)
}

/** Stage 2 of SANCTITY: interactive schematic map highlighting sanctity zones from outer walls inward. */
internal class SanctityMapRound(val level: Difficulty, random: Random) : Challenge {
    val stations: List<Int> = pickSanctityZones(when (level) {
        Difficulty.LITTLE -> 4
        Difficulty.BIG -> 5
        else -> 6
    }, random)
    val optionsByStation: List<List<Int>> = stations.map { sanctityChoices(it, random) }

    override val question = Reading("אי|זו דר|גת ק|דו|שה מ|סו|מ|נת ב|מ|פה?",
        "ʔˈej|zo daʁ|ɡˈat ke|du|ʃˈa me|su|mˈe|net ba|ma|pˈa")
    override val readings = degrees
    override val source = "מפת עשר הקדושות · תרשים סכמטי מן החוץ פנימה\nכלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב"
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp
    override val varietyKey get() = "MAP:${stations.joinToString(",")}"

    private var step by mutableIntStateOf(0)
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)
    override val progressValue get() = step

    override fun onNumber(index: Int): Boolean? {
        val opts = optionsByStation.getOrNull(step) ?: return null
        val chosen = opts.getOrNull(index) ?: return null
        return submit(chosen, index)
    }

    private fun submit(chosenDegree: Int, slot: Int): Boolean? {
        hint.dismiss()
        if (chosenDegree != stations[step]) {
            miss = slot
            attempt++
            return false
        }
        miss = null
        if (step < stations.lastIndex) {
            step++
            return null
        }
        return true
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val currentStep = step.coerceAtMost(stations.lastIndex)
        val target = stations[currentStep]
        val opts = optionsByStation[currentStep]
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        Column(
            Modifier.fillMaxSize().testTag("sanctity-map"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "תחנה ${currentStep + 1} מתוך ${stations.size} · מן החוץ (1) אל הקודש פנימה (10)",
                Modifier.testTag("sanctity-map-progress").semantics { liveRegion = LiveRegionMode.Polite },
                color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )
            SchematicSanctityMap(
                target = target,
                completed = stations.take(if (solved) stations.size else currentStep).toSet(),
                showNumbers = level == Difficulty.LITTLE || hint.visible || solved,
                modifier = Modifier.weight(1f).fillMaxWidth().heightIn(min = 190.dp),
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in opts.indices.chunked(2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (slot in row) {
                            val degreeIndex = opts[slot]
                            val right = (solved || hint.visible) && degreeIndex == target
                            val bg = when {
                                solved && degreeIndex == target -> Color(0xFFCCF1DF)
                                hint.visible && degreeIndex == target -> Color(0xFFFFE5AC)
                                miss == slot -> Color(0xFFFFD7CD)
                                else -> Color.White
                            }
                            Pressable(
                                Modifier.weight(1f), bg, if (miss == slot) Color(0xFFB52F1E) else Teal,
                                enabled = !solved, tag = "sanctity-map-choice-$slot",
                                onPreview = { reader.read(degrees[degreeIndex]) },
                                onClick = {
                                    when (submit(degreeIndex, slot)) {
                                        true -> answer(true)
                                        false -> answer(false)
                                        null -> reader.read(degrees[degreeIndex])
                                    }
                                },
                            ) {
                                BasicText(
                                    degrees[degreeIndex].text,
                                    Modifier.fillMaxWidth().height(54.dp).wrapContentHeight().padding(horizontal = 8.dp),
                                    maxLines = 2, autoSize = TextAutoSize.StepBased(12.sp, 20.sp),
                                    style = TextStyle(color = if (right) Ink else Ink, fontFamily = Body,
                                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchematicSanctityMap(
    target: Int,
    completed: Set<Int>,
    showNumbers: Boolean,
    modifier: Modifier,
) {
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFFFAECCE)).padding(8.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Ten nested schematic rectangular enclosures moving inward from outer walled cities to the Holy of Holies.
            for (i in 0 until 10) {
                val frac = i / 10f
                val left = w * (0.02f + frac * 0.44f)
                val top = h * (0.04f + frac * 0.36f)
                val right = w * (0.98f - frac * 0.28f)
                val bottom = h * (0.96f - frac * 0.36f)
                val rectSize = Size((right - left).coerceAtLeast(16f), (bottom - top).coerceAtLeast(16f))
                val isTarget = i == target
                val isDone = i in completed
                drawRoundRect(
                    color = tenBandColors[i],
                    topLeft = Offset(left, top),
                    size = rectSize,
                    cornerRadius = CornerRadius(14f * (1f - frac * 0.5f)),
                )
                drawRoundRect(
                    color = when {
                        isTarget -> Color(0xFFD63B1F)
                        isDone -> Teal
                        else -> Paper
                    },
                    topLeft = Offset(left, top),
                    size = rectSize,
                    cornerRadius = CornerRadius(14f * (1f - frac * 0.5f)),
                    style = Stroke(if (isTarget) 5f else 2f),
                )
            }
            // Pin marking the target zone along the outer-to-inner axis.
            val tFrac = target / 10f
            val pinX = w * (0.045f + tFrac * 0.44f) + (if (target == 9) w * 0.08f else w * 0.02f)
            val pinY = h * 0.50f
            drawCircle(Color.White, 16f, Offset(pinX, pinY))
            drawCircle(Color(0xFFD63B1F), 12f, Offset(pinX, pinY))
            drawCircle(Color(0xFFFFD77C), 5f, Offset(pinX, pinY))
        }
        if (showNumbers) {
            Text(
                "דרגה ${target + 1} מתוך 10",
                Modifier.align(Alignment.TopEnd).padding(6.dp)
                    .background(Teal, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            )
        }
    }
}

internal data class SanctityTourStep(val from: Int, val inward: Boolean) {
    val answer: Int get() = if (inward) from + 1 else from - 1
}

/** Stage 3 of SANCTITY: step-by-step interactive tour progressing inward/outward across the ten levels. */
internal class SanctityTourRound(val level: Difficulty, random: Random) : Challenge {
    val steps: List<SanctityTourStep> = buildList {
        val count = when (level) {
            Difficulty.LITTLE -> 4
            Difficulty.BIG -> 5
            else -> 6
        }
        val inwardStarts = (0..8).shuffled(random)
        for (i in 0 until count) {
            val inward = level == Difficulty.LITTLE || i % 2 == 0
            val from = if (inward) inwardStarts[i] else (1..9).first { candidate -> none { it.from == candidate && !it.inward } }
                .let {
                    (1..9).shuffled(random).first { c -> none { it.from == c && !it.inward } }
                }
            add(SanctityTourStep(from, inward))
        }
    }
    val optionsByStep: List<List<Int>> = steps.map { step ->
        val nearby = listOf(step.from, step.answer - 1, step.answer + 1, step.answer - 2, step.answer + 2)
            .filter { it in degrees.indices && it != step.answer && it != step.from }
            .distinct()
            .shuffled(random)
        val filler = degrees.indices.filter { it != step.answer && it != step.from && it !in nearby }.shuffled(random)
        (listOf(step.answer) + (nearby + filler).take(3)).shuffled(random)
    }

    override val question = Reading("סי|ור ב|ד|רך אל ה|קו|דש", "si|jˈuʁ ba|dˈe|ʁeχ ʔel ha|kˈo|deʃ")
    override val readings = degrees
    override val source = "סיור בעשר הקדושות · צעד אחר צעד\nכלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב"
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp
    override val varietyKey get() = "TOUR:${steps.joinToString(",") { "${it.from}:${it.inward}" }}"

    private var index by mutableIntStateOf(0)
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)
    override val progressValue get() = index

    override fun onNumber(index: Int): Boolean? {
        val opts = optionsByStep.getOrNull(this.index) ?: return null
        val chosen = opts.getOrNull(index) ?: return null
        return submit(chosen, index)
    }

    private fun submit(chosenDegree: Int, slot: Int): Boolean? {
        hint.dismiss()
        if (chosenDegree != steps[index].answer) {
            miss = slot
            attempt++
            return false
        }
        miss = null
        if (index < steps.lastIndex) {
            index++
            return null
        }
        return true
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val currentIdx = index.coerceAtMost(steps.lastIndex)
        val tourStep = steps[currentIdx]
        val opts = optionsByStep[currentIdx]
        val walked = steps.take(if (solved) steps.size else currentIdx).map { it.answer }.toSet()
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        Column(
            Modifier.fillMaxSize().testTag("sanctity-tour"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Schematic 10-station progress path showing current position & direction.
            Column(
                Modifier.fillMaxWidth().background(Color(0xFFFAECCE), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "צעד ${currentIdx + 1} מתוך ${steps.size}",
                    Modifier.testTag("sanctity-tour-progress").semantics { liveRegion = LiveRegionMode.Polite },
                    color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in 0 until 10) {
                        val isHere = i == tourStep.from
                        val isTarget = (solved || hint.visible) && i == tourStep.answer
                        val isWalked = i in walked
                        val bg = when {
                            isHere -> Color(0xFFFFD77C)
                            isTarget -> Teal
                            isWalked -> Color(0xFF76C4B0)
                            else -> tenBandColors[i]
                        }
                        Box(
                            Modifier.weight(1f).height(34.dp)
                                .background(bg, CircleShape)
                                .border(if (isHere || isTarget) 2.5.dp else 1.dp, if (isHere) Ink else Paper, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${i + 1}",
                                color = if (isTarget || (!isHere && i >= 8)) Color.White else Ink,
                                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                            )
                        }
                    }
                }
                val directionPrompt = if (tourStep.inward)
                    "עומדים ב: ${degrees[tourStep.from].text} ← מהי הדרגה הבאה פנימה?"
                else
                    "עומדים ב: ${degrees[tourStep.from].text} → מהי הדרגה שלפניה מבחוץ?"
                Text(
                    directionPrompt,
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    color = Ink, fontFamily = Heading, fontWeight = FontWeight.Bold,
                    fontSize = 20.sp, textAlign = TextAlign.Center,
                )
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in opts.indices.chunked(2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (slot in row) {
                            val degreeIndex = opts[slot]
                            val bg = when {
                                solved && degreeIndex == tourStep.answer -> Color(0xFFCCF1DF)
                                hint.visible && degreeIndex == tourStep.answer -> Color(0xFFFFE5AC)
                                miss == slot -> Color(0xFFFFD7CD)
                                else -> Color.White
                            }
                            Pressable(
                                Modifier.weight(1f), bg, if (miss == slot) Color(0xFFB52F1E) else Teal,
                                enabled = !solved, tag = "sanctity-tour-choice-$slot",
                                onPreview = { reader.read(degrees[degreeIndex]) },
                                onClick = {
                                    when (submit(degreeIndex, slot)) {
                                        true -> answer(true)
                                        false -> answer(false)
                                        null -> reader.read(degrees[degreeIndex])
                                    }
                                },
                            ) {
                                BasicText(
                                    degrees[degreeIndex].text,
                                    Modifier.fillMaxWidth().height(54.dp).wrapContentHeight().padding(horizontal = 8.dp),
                                    maxLines = 2, autoSize = TextAutoSize.StepBased(12.sp, 20.sp),
                                    style = TextStyle(color = Ink, fontFamily = Body,
                                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
