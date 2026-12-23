package com.doradsoft.ulpan.shopping

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.money.moneyReading
import com.doradsoft.ulpan.money.moneyText
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.sin

private val shopQuestion = Reading("קנו ה|כול ב|תק|ציב", "knˈu ha|kˈol ba|tak|tsˈiv")
private val budgetWord = Reading("תק|ציב", "tak|tsˈiv")
private val payLess = Reading("אפ|שר ל|ש|לם פ|חות", "ʔef|ʃˈaʁ le|ʃa|lˈem pa|χˈot")
private val inBudget = Reading("ק|ני|נו ב|תק|ציב!", "ka|nˈi|nu ba|tak|tsˈiv")

internal const val CART_ROOM = 10

/**
 * A shelf with real price tags, a shopping list and a budget that only the cheapest way keeps. The round ends by itself when everything on
 * the list is in the cart and the budget is kept. A full list that costs more is a miss, and the player takes things out of the cart.
 */
internal class ShopRound(val list: List<Need>, val packs: List<Pack>) : Challenge {
    val best = cheapest(list, packs)
    val budget = packs.indices.sumOf { packs[it].cost(best[it]) }

    override val question = shopQuestion
    override val source = "משווים את המחיר לאותה כמות. תרגיל לימודי, לא ייעוץ צרכני"
    override val autoReadings get() = list.map { it.reading } + (budgetWord + moneyReading(budget))
    override val readings get() = packs.map { it.reading }
    override val completionReading get() = inBudget
    override val missReading get() = payLess
    override val varietyKey get() = "${list.map { "${it.product}${it.amount}" }}"
    override val hint = TimedHint(8000)
    override val minimumHeight = 640.dp
    override val progressValue get() = steps

    /** The places of the packs in the cart, in the order of buying. */
    internal var cart by mutableStateOf(emptyList<Int>())
        private set
    private var attempt by mutableIntStateOf(0)
    private var steps by mutableIntStateOf(0)

    val total get() = packs.indices.sumOf { i -> packs[i].cost(cart.count { it == i }) }
    fun bought(need: Need) = cart.sumOf { if (packs[it].product == need.product) packs[it].amount else 0 }
    private val full get() = list.all { bought(it) >= it.amount }

    internal fun add(pack: Int): Boolean? {
        if (pack !in packs.indices || cart.size >= CART_ROOM || full && total <= budget) return null
        hint.dismiss()
        cart = cart + pack
        if (!full || total <= budget) steps++ else attempt++
        if (!full) return null
        return total <= budget
    }

    internal fun remove(place: Int): Boolean? {
        if (place !in cart.indices) return null
        hint.dismiss()
        cart = cart.filterIndexed { i, _ -> i != place }
        steps++
        return if (full && total <= budget) true else null
    }

    /** What the hint shows: a pack to add, or else a place in the cart to clear. */
    internal val nextPack get() = packs.indices.firstOrNull { i -> cart.count { it == i } < best[i] }.takeIf { extra == null }
    internal val extra get() = cart.indices.lastOrNull { place -> cart.count { it == cart[place] } > best[cart[place]] }

    override fun onNumber(index: Int): Boolean? = add(index)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(packs.map { it.picture })
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun buy(pack: Int) {
            if (solved) return
            val before = cart.size
            val result = add(pack)
            if (result == null && cart.size > before) reader.preview(packs[pack].reading)
            result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).background(Color(0xFFFFF7D6), RoundedCornerShape(12.dp)).border(2.dp, Color(0xFFE4C768), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp).testTag("list")) {
                    for (need in list) {
                        val done = bought(need) >= need.amount
                        Text((if (done) "✓ " else "") + need.reading.text, Modifier.answerClick(onPreview = { reader.preview(need.reading) }) { reader.preview(need.reading) },
                            color = if (done) Color(0xFF2E8B45) else Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp)
                    }
                }
                Meter(reader, Modifier.weight(1.25f))
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).zIndex(1f), Alignment.Center) {
                val shelves = packs.indices.groupBy { packs[it].product }.values.toList()
                // On a wide screen two shelves stand side by side.
                val rows = if (maxWidth > 620.dp) listOf(shelves) else shelves.map { listOf(it) }
                val height = minOf((maxHeight - 8.dp * (rows.size - 1)) / rows.size, 330.dp)
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    for (row in rows) Row(Modifier.fillMaxWidth().height(height).zIndex(1f), Arrangement.spacedBy(12.dp)) {
                        for (shelf in row) Row(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFF3E3C6), RoundedCornerShape(14.dp)).drawBehind {
                            drawRoundRect(Color(0xFF8A5A33), Offset(0f, size.height - 14.dp.toPx()), Size(size.width, 14.dp.toPx()), CornerRadius(7.dp.toPx()))
                        }.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 18.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                            val largest = shelf.maxOf { packs[it].amount }
                            for (i in shelf) {
                                val pack = packs[i]
                                val scale = if (largest == pack.amount || pack.product == Product.YOGURT) 1f else 0.72f + 0.28f * pack.amount / largest
                                if (solved) Box(Modifier.weight(1f).widthIn(max = 190.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Color.White)
                                    .border(if (best[i] > 0) 5.dp else 2.dp, if (best[i] > 0) Color(0xFF3FA35B) else Color(0xFFDFD5BF), RoundedCornerShape(18.dp))) {
                                    Label(pack, pictures.getValue(pack.picture), scale, true)
                                } else DragCard("pack-$i", pack.reading, hint.visible && nextPack == i, 0f, places, reader, { over = it != null }, { buy(i) }, { buy(i) },
                                    Modifier.weight(1f).widthIn(max = 190.dp).fillMaxHeight()) { Label(pack, pictures.getValue(pack.picture), scale, false) }
                            }
                        }
                    }
                }
            }
            Cart(pictures, over, shake.value, solved, reader, Modifier.onGloballyPositioned { places[Unit] = it.boundsInRoot() }) { place -> if (!solved) remove(place)?.let(answer) }
        }
    }

    /** The package over its price tag. At the end the tag also shows the price for the same amount. */
    @Composable
    private fun Label(pack: Pack, picture: ImageBitmap, scale: Float, solved: Boolean) = Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        pack.deal.reading?.let {
            Text(it.text, Modifier.background(Color(0xFFE5432F), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 1.dp), color = Color.White,
                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) { Image(picture, null, Modifier.fillMaxSize(scale), alignment = Alignment.BottomCenter) }
        Column(Modifier.fillMaxWidth().background(Color(0xFFFFE36B), RoundedCornerShape(8.dp)).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(moneyText(pack.price), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 26.sp, maxLines = 1)
            val small: TextUnit = 14.sp
            if (solved) Text(pack.unitText, Modifier.testTag("unit"), color = Color(0xFF1E6B36), fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = small, lineHeight = 17.sp, textAlign = TextAlign.Center)
            else pack.size?.let { Text(it.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = small, lineHeight = 17.sp, maxLines = 1) }
        }
    }

    @Composable
    private fun Meter(reader: BoardReader<Reading>, modifier: Modifier) {
        val part by animateFloatAsState((total.toFloat() / budget).coerceAtMost(1f), label = "budget")
        val over = total > budget
        val words = budgetWord + moneyReading(budget)
        Column(modifier.answerClick(onPreview = { reader.preview(words) }) { reader.preview(words) }.testTag("budget")) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(words.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp)
                Text(moneyText(total).takeIf { total > 0 }.orEmpty(), Modifier.testTag("total"), color = if (over) Color(0xFFC92F2F) else Color(0xFF2E8B45), fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp, lineHeight = 23.sp)
            }
            Box(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFE3E0D6)).drawBehind {
                val width = size.width * part
                drawRect(if (over) Color(0xFFD9483B) else Color(0xFF55B06B), Offset(size.width - width, 0f), Size(width, size.height))
            })
        }
    }

    @Composable
    private fun Cart(pictures: Map<String, ImageBitmap>, lit: Boolean, shake: Float, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier, onRemove: (Int) -> Unit) {
        BoxWithConstraints(modifier.fillMaxWidth().height(104.dp).graphicsLayer { translationX = sin(shake * 22f) * 10.dp.toPx() * shake }.drawBehind {
            val metal = if (lit) Color(0xFFE79D13) else Color(0xFF7C8794)
            val line = 4.dp.toPx()
            val floor = size.height - 18.dp.toPx()
            drawRoundRect(Color(0xFFEFF3F6), Offset(0f, 4.dp.toPx()), Size(size.width, floor - 4.dp.toPx()), CornerRadius(14.dp.toPx()))
            for (i in 1..13) drawLine(Color(0xFFCBD4DC), Offset(size.width * i / 14, 8.dp.toPx()), Offset(size.width * (0.03f + 0.94f * i / 14), floor), 2.dp.toPx())
            for (i in 1..2) drawLine(Color(0xFFCBD4DC), Offset(0f, floor * i / 3), Offset(size.width, floor * i / 3), 2.dp.toPx())
            drawRoundRect(metal, Offset(line / 2, 4.dp.toPx()), Size(size.width - line, floor - 4.dp.toPx()), CornerRadius(14.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(line))
            for (x in listOf(0.16f, 0.84f)) drawCircle(Color(0xFF3A4250), 9.dp.toPx(), Offset(size.width * x, size.height - 9.dp.toPx()))
        }.testTag("cart")) {
            val side = minOf(66.dp, (maxWidth - 24.dp) / maxOf(cart.size, 1))
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp), Arrangement.spacedBy(0.dp, Alignment.CenterHorizontally)) {
                cart.forEachIndexed { place, pack ->
                    val reading = packs[pack].reading
                    Box(Modifier.size(side, 66.dp).answerClick(enabled = !solved, onPreview = { reader.preview(reading) }) { onRemove(place) }
                        .border(if (!solved && hint.visible && extra == place) 4.dp else 0.dp, if (!solved && hint.visible && extra == place) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("cart-$place").semantics { contentDescription = reading.text }, Alignment.Center) {
                        Image(pictures.getValue(packs[pack].picture), null, Modifier.fillMaxSize(0.94f))
                    }
                }
            }
        }
    }
}
