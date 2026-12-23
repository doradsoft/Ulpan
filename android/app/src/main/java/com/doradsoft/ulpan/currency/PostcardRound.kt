package com.doradsoft.ulpan.currency

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.random.Random

private val postcardQuestion = Reading("איך מ|של|מים כאן?", "ʔˈeχ me|ʃal|mˈim kˈan")
private val allMatched = Reading("טס|נו סביב ה|עו|לם!", "tˈas|nu svˈiv ha|ʔo|lˈam")

/** Postcards from the world. The player puts the money of every country on its postcard, by its symbol or by its international code. */
internal class PostcardRound(val cards: List<Currency>, val codes: Boolean, random: Random) : Challenge {
    val notes = cards.shuffled(random)
    override val question = postcardQuestion
    override val source = if (codes) "בכל העולם כותבים את אותן שלוש אותיות" else "לכל מטבע יש סימן"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.flatMap { listOf(it.reading, it.country) }
    override val completionReading get() = allMatched
    override val missReading get() = missed?.reading
    override val varietyKey get() = "$codes:${cards.map { it.code }.sorted()}"
    override val hint = TimedHint(5000)
    override val minimumHeight = 600.dp
    override val progressValue get() = matched.size

    internal var matched by mutableStateOf(emptySet<Currency>())
        private set
    internal var picked by mutableStateOf<Currency?>(null)
        private set
    private var missed by mutableStateOf<Currency?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(note: Currency) {
        hint.dismiss()
        picked = if (picked == note) null else note
    }

    internal fun put(note: Currency, card: Currency): Boolean? {
        if (note in matched || card in matched) return null
        hint.dismiss()
        picked = null
        if (note != card) {
            missed = note
            attempt++
            return false
        }
        missed = null
        matched = matched + note
        return if (matched.size == cards.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(cards.map { it.picture })
        val places = remember { mutableStateMapOf<Currency, Rect>() }
        var over by remember { mutableStateOf<Currency?>(null) }
        val shake = rememberShake(attempt)
        fun give(note: Currency, card: Currency) {
            if (solved) return
            val result = put(note, card)
            if (result == null && note in matched) reader.preview(note.reading)
            result?.let(answer)
        }
        val next = if (hint.visible) (picked ?: notes.firstOrNull { it !in matched }) else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                val columns = if (maxWidth > 620.dp) (if (cards.size > 4) 3 else 2) else 2
                val rows = cards.chunked(columns)
                val width = minOf((maxWidth - 10.dp * (columns - 1)) / columns, (maxHeight - 10.dp * (rows.size - 1)) / rows.size * 1.35f)
                val height = minOf((maxHeight - 10.dp * (rows.size - 1)) / rows.size, width)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (row in rows) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (card in row) {
                            val done = card in matched
                            val lit = over == card || next == card || picked != null && !done
                            Column(Modifier.size(width, height).onGloballyPositioned { places[card] = it.boundsInRoot() }.clip(RoundedCornerShape(12.dp)).background(Color.White)
                                .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else if (done) Color(0xFF3FA35B) else Color(0xFFDFD5BF), RoundedCornerShape(12.dp))
                                .answerClick(onPreview = { reader.preview(card.country) }) { picked?.let { give(it, card) } ?: reader.preview(card.country) }
                                .padding(7.dp).testTag("card-$card").semantics { contentDescription = card.country.text }) {
                                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                                    Image(pictures.getValue(card.picture), null, Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                                    if (done) ForeignNote(card, if (codes) card.code else card.symbol, width * 0.5f, Modifier.testTag("stamp-$card"))
                                }
                                Text(if (done) "${card.country.text} · ${card.reading.text}" else card.country.text, Modifier.fillMaxWidth().padding(top = 2.dp), color = Ink, fontFamily = Body,
                                    fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (!solved) BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f)) {
                val columns = if (maxWidth < 620.dp && notes.size > 4) 3 else notes.size
                val width = minOf((maxWidth - 10.dp * (columns - 1)) / columns, 130.dp)
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                    for (row in notes.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (note in row) Box(Modifier.size(width, width * 0.66f)) {
                            if (note !in matched) DragCard("note-$note", note.reading, picked == note || next == note, if (missed == note) shake.value else 0f, places, reader, { over = it },
                                { give(note, it) }, { if (!solved) { pick(note); reader.preview(note.reading) } }, Modifier.fillMaxSize()) {
                                ForeignNote(note, if (codes) note.code else note.symbol, width * 0.88f)
                            }
                        }
                    }
                }
            }
        }
    }
}
