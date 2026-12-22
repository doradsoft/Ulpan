package com.doradsoft.ulpan.sanctity

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.PuzzleLayout
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal data class Appointment(
    val year: Int, val date: String, val names: List<String>, val voice: Reading,
) {
    companion object {
        fun parse(line: String): Appointment {
            val row = line.split('\t')
            val people = row.drop(2).chunked(2)
            val spelling = people.joinToString(" ") { it.first() }
            val sound = people.joinToString(" ") { it.last() }
            return Appointment(row[0].toInt(), row[1], people.map { it.first().replace("|", "") },
                Reading(spelling, sound))
        }
    }
}

@Composable
internal fun rememberTimeline(game: Game): List<Appointment> {
    val assets = LocalContext.current.assets
    return remember(game) {
        assets.open(game.name.lowercase() + ".tsv").bufferedReader().useLines { rows ->
            rows.filter { it.isNotBlank() }.map(Appointment::parse).toList()
        }
    }
}

@Composable
internal fun AppointmentScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val roster = rememberTimeline(game)
    ChallengeRounds(game, home, level) { age, random -> appointmentRounds(roster, age, random) }
}

internal fun appointmentRounds(roster: List<Appointment>, level: Difficulty, random: Random): List<SacredRound> {
    // For older players pick nine from a closer interval; allow wider jitter when the roster is short.
    val window = if (level == Difficulty.TEEN && roster.size > 11) {
        val span = minOf(roster.size, 11)
        val start = random.nextInt(roster.size - span + 1)
        roster.subList(start, start + span)
    } else roster
    val sample = window.shuffled(random).take(9)
    val rows = if (level == Difficulty.TEEN) {
        val sorted = sample.sortedBy { it.year }.toMutableList()
        // Mildly vary triple boundaries while keeping every triple closely spaced in time.
        if (random.nextBoolean()) sorted[2] = sorted[3].also { sorted[3] = sorted[2] }
        if (random.nextBoolean()) sorted[5] = sorted[6].also { sorted[6] = sorted[5] }
        sorted
    } else sample
    return rows.chunked(3).shuffled(random).map { row ->
        val terms = row.sortedBy { it.year }
        val formation = if (terms.first().names.size == 1) Formation.INDIVIDUAL else Formation.JOINT
        SacredRound(formation, terms.map { it.voice }, level, random, appointments = terms)
    }
}

internal fun timelineLayout(width: Float, height: Float, dp: Float): PuzzleLayout {
    val gap = minOf(10 * dp, width / 45, height / 45)
    val spine = minOf(29 * dp, width * .06f)
    val w = (width - spine - gap * 3) / 2
    val h = (height - gap * 4) / 3
    fun column(x: Float) = List(3) { i ->
        val y = gap + i * (h + gap)
        Rect(x, y, x + w, y + h)
    }
    return PuzzleLayout(Rect(0f, 0f, width, height), column(width - w - gap), column(spine + gap))
}

@Composable
internal fun Timeline(modifier: Modifier) {
    Canvas(modifier.background(Color(0xFFF7EBD7), RoundedCornerShape(18.dp))) {
        val x = minOf(29.dp.toPx(), size.width * .06f) / 2
        val r = x * .56f
        drawLine(Teal, Offset(x, size.height / 6), Offset(x, size.height * 5 / 6), 2.dp.toPx())
        repeat(3) { i ->
            val at = Offset(x, (i + .5f) * size.height / 3)
            drawCircle(Teal, r, at)
            drawCircle(Color(0xFFFFCA56), r * .62f, at)
        }
    }
}

private fun portraits(assets: AssetManager) =
    assets.open("rabbi_portraits.tsv").bufferedReader().useLines { lines ->
        lines.filter(String::isNotBlank).associate { it.substringBefore('\t') to it.substringAfter('\t') }
    }

@Composable
internal fun AppointmentPlate(
    appointment: Appointment, showPeople: Boolean, showYear: Boolean, active: Boolean,
    filled: Boolean, wrong: Boolean, modifier: Modifier,
) {
    val assets = LocalContext.current.assets
    val pictures = remember(assets) { portraits(assets) }
    val shape = RoundedCornerShape(14.dp)
    val edge = when { wrong -> Color(0xFFBA4634); active -> Color(0xFFDE9418); filled -> Teal; else -> Color(0xFFCDB68D) }
    val surface = when {
        wrong -> Color(0xFFFFDED5)
        filled -> Color(0xFFD9F6E9)
        active -> Color(0xFFFFE5AC)
        else -> Color.White
    }
    val style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
    Column(modifier.background(surface, shape).border(2.dp, edge, shape).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (showYear) {
            val area = if (showPeople) Modifier.weight(.57f) else Modifier.fillMaxHeight()
            BasicText(appointment.date, area.fillMaxWidth().wrapContentHeight(),
                style = style.copy(color = Teal), maxLines = 1,
                autoSize = TextAutoSize.StepBased(9.sp, if (showPeople) 19.sp else 28.sp))
        }
        if (showPeople) for (name in appointment.names) {
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                val stem = pictures[name]
                if (stem != null) {
                    val image = remember(stem) {
                        assets.open("portraits/$stem.webp").use { checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap() }
                    }
                    Image(image, null, Modifier.fillMaxWidth(.28f).heightIn(max = 98.dp).fillMaxHeight())
                }
                BasicText(name, Modifier.weight(1f), style = style, maxLines = 3,
                    autoSize = TextAutoSize.StepBased(9.sp, 22.sp, .5.sp))
            }
        }
    }
}
