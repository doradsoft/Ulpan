package com.doradsoft.ulpan.sabbath

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.DragCard
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.rememberShake
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.random.Random

/** What lies on a table, and whether it makes a meal for the kiddush. */
internal enum class Served(val picture: String?, val reading: Reading, val meal: Boolean) {
    BREAD("challah", Reading("ח|לות", "χa|lˈot"), true),
    CAKE("cake", Reading("עו|גה", "ʔu|ɡˈa"), true),
    FRUIT("apple", Reading("פרי", "pʁˈi"), false),
    NOTHING(null, Reading("שול|חן ריק", "ʃul|χˈan ʁˈek"), false),
}

private val placeQuestion = Reading("אי|פה מ|קד|שים?", "ʔˈej|fo me|kad|ʃˈim")
private val withMeal = Reading("קי|דוש במ|קום ס|עו|דה", "ki|dˈuʃ bim|kˈom se|ʔu|dˈa")
private val noMeal = Reading("אין כאן ס|עו|דה", "ʔˈejn kˈan se|ʔu|dˈa")
private val cup = Reading("ג|בי|ע", "ɡa|vˈi|a")

/** Four tables, and cups of kiddush for those where one eats. Keep in sync with SwiftUI. */
internal class PlaceRound(random: Random) : Challenge {
    val tables = Served.entries.shuffled(random)
    override val question = placeQuestion
    override val source = "אורח חיים רע״ג ה׳. יש שמקפידים על סעודה עם לחם"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = tables.map { it.reading } + cup
    override val completionReading get() = withMeal
    override val missReading get() = noMeal
    override val varietyKey get() = "$tables"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = blessed.size

    internal var blessed by mutableStateOf(emptySet<Served>())
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun put(table: Served): Boolean? {
        if (table in blessed) return null
        hint.dismiss()
        if (!table.meal) {
            attempt++
            return false
        }
        blessed = blessed + table
        return if (blessed.size == tables.count { it.meal }) true else null
    }

    override fun onNumber(index: Int): Boolean? = tables.getOrNull(index)?.let(::put)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(tables.mapNotNull { it.picture } + "kiddush_cup")
        val places = remember { mutableStateMapOf<Served, Rect>() }
        var over by remember { mutableStateOf<Served?>(null) }
        var picked by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun give(table: Served) {
            if (solved) return
            picked = false
            val result = put(table)
            if (result == null) reader.preview(table.reading) else answer(result)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            for (row in tables.chunked(2)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                for (table in row) {
                    val there = table.meal && (solved || table in blessed)
                    val lit = !solved && (over == table || hint.visible && table.meal && !there)
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[table] = it.boundsInRoot() }.clip(RoundedCornerShape(20.dp))
                        .border(if (lit) 5.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(20.dp))
                        .answerClick(onPreview = { reader.preview(table.reading) }) { if (picked) give(table) else reader.preview(table.reading) }.testTag("table-$table"), Alignment.BottomCenter) {
                        Canvas(Modifier.fillMaxSize()) {
                            val top = size.height * 0.68f
                            drawRect(if (there) Color(0xFFFFE2A6) else Color(0xFFCBBFD0))
                            drawRect(Color(0xFFB98452), Offset(0f, size.height * 0.92f), Size(size.width, size.height * 0.08f))
                            for (x in listOf(0.16f, 0.8f)) drawRect(Color(0xFF8A5B36), Offset(size.width * x, top), Size(size.width * 0.04f, size.height * 0.27f))
                            drawRoundRect(Color(0xFFFDFBF4), Offset(size.width * 0.06f, top - size.height * 0.02f), Size(size.width * 0.88f, size.height * 0.15f), CornerRadius(8.dp.toPx()))
                        }
                        val side = minOf(maxHeight * 0.46f, maxWidth * 0.46f)
                        Row(Modifier.padding(bottom = maxHeight * 0.31f), Arrangement.spacedBy(4.dp), Alignment.Bottom) {
                            if (there) Image(pictures.getValue("kiddush_cup"), null, Modifier.size(side * 0.8f))
                            table.picture?.let { Image(pictures.getValue(it), table.reading.text, Modifier.size(side), Alignment.BottomCenter) }
                        }
                    }
                }
            }
            if (!solved) Hand(listOf(0), { true }, 100.dp, 2) { _, modifier ->
                DragCard("cup", cup, picked, shake.value, places, reader, { over = it }, { give(it) }, {
                    picked = true
                    reader.preview(cup)
                }, modifier) { Image(pictures.getValue("kiddush_cup"), null, Modifier.fillMaxSize().padding(6.dp)) }
            }
        }
    }
}
