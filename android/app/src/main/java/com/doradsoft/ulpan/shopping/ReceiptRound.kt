package com.doradsoft.ulpan.shopping

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.money.moneyReading
import com.doradsoft.ulpan.money.moneyText
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.sin
import kotlin.random.Random

private val receiptQuestion = Reading("מצ|או את ה|ט|עות ב|ק|ב|לה", "mits|ʔˈu ʔˈet ha|ta|ʔˈut ba|ka|ba|lˈa")
private val receiptQuestions = Reading("מצ|או שתי ט|עו|יות ב|ק|ב|לה", "mits|ʔˈu ʃtˈej ta|ʔu|jˈot ba|ka|ba|lˈa")
private val altogether = Reading("ב|י|חד", "be|jˈa|χad")
private val lineRight = Reading("ה|שו|רה ה|זאת נ|כו|נה", "ha|ʃu|ʁˈa ha|zˈot ne|χo|nˈa")
private val fixed = Reading("ה|ק|ב|לה תוק|נה", "ha|ka|ba|lˈa tuk|nˈa")

internal enum class Mistake(val reading: Reading) {
    TWICE(Reading("חי|יבו פ|ע|מ|יים", "χij|vˈu pa|ʔa|mˈa|jim")),
    PRICE(Reading("ה|מ|חיר לא נ|כון", "ha|me|χˈiʁ lˈo na|χˈon")),
    STRANGE(Reading("את זה לא ק|ני|נו", "ʔˈet zˈe lˈo ka|nˈi|nu")),
    DEAL(Reading("ה|מב|צע לא י|רד", "ha|miv|tsˈa lˈo ja|ʁˈad")),
}

/** A line of the receipt. [right] is what it should have cost. */
internal class Charge(val product: Product, val count: Int, val amount: Int, val right: Int, val mistake: Mistake? = null) {
    val name: Reading get() = if (count == 1) product.reading else product.reading + amountReading(Measure.UNITS, count)
    val reading: Reading get() = name + moneyReading(amount)
}

/** The bags of the player with their price tags, and a receipt with mistakes. The round ends when every mistake is found. */
internal class ReceiptRound(val goods: List<Pair<Pack, Int>>, val charges: List<Charge>) : Challenge {
    val mistakes = charges.count { it.mistake != null }
    override val question = if (mistakes == 1) receiptQuestion else receiptQuestions
    override val source = "משווים בין הקבלה למה שקנינו"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = charges.map { it.reading }
    override val completionReading get() = fixed
    override val missReading get() = lineRight
    override val varietyKey get() = charges.joinToString { "${it.product}${it.amount}${it.mistake}" }
    override val hint = TimedHint(9000)
    override val minimumHeight = 600.dp
    override val progressValue get() = found.size

    internal var found by mutableStateOf(emptySet<Charge>())
        private set
    private var wrong by mutableStateOf<Charge?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Either of two equal lines can be the one that is charged twice. */
    internal fun mark(charge: Charge): Boolean? {
        if (charge in found) return null
        hint.dismiss()
        val twin = charges.firstOrNull { it.mistake == Mistake.TWICE && it.product == charge.product }
        val hit = if (charge.mistake != null) charge else twin
        if (hit != null && hit in found) return null
        if (hit == null) {
            wrong = charge
            attempt++
            return false
        }
        found = found + hit
        return if (found.size == mistakes) true else null
    }

    val total get() = charges.sumOf { if (it in found) it.right else it.amount }

    override fun onNumber(index: Int): Boolean? = charges.getOrNull(index)?.let(::mark)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(goods.map { it.first.picture })
        val shake = rememberShake(attempt)
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            if (maxWidth > 620.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(18.dp)) {
                Belt(pictures, reader, Modifier.weight(1.2f).fillMaxHeight(), 3)
                Paper(shake.value, solved, reader, answer, Modifier.weight(1f).fillMaxHeight())
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
                Belt(pictures, reader, Modifier.fillMaxWidth().weight(0.9f), 3)
                Paper(shake.value, solved, reader, answer, Modifier.fillMaxWidth().weight(1f))
            }
        }
    }

    /** What was bought, on the belt of the till. */
    @Composable
    private fun Belt(pictures: Map<String, ImageBitmap>, reader: BoardReader<Reading>, modifier: Modifier, columns: Int) =
        BoxWithConstraints(modifier.background(Color(0xFF3A4250), RoundedCornerShape(20.dp)).padding(10.dp).testTag("belt"), Alignment.Center) {
            val rows = goods.chunked(columns)
            val tall = minOf((maxHeight - 8.dp * (rows.size - 1)) / rows.size, 210.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in rows) Row(Modifier.fillMaxWidth().height(tall), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    for ((pack, count) in row) Column(Modifier.weight(1f, fill = false).widthIn(max = 180.dp).fillMaxHeight().background(Color.White, RoundedCornerShape(14.dp))
                        .answerClick(onPreview = { reader.preview(pack.reading) }) { reader.preview(pack.reading) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        pack.deal.reading?.let {
                            Text(it.text, Modifier.background(Color(0xFFE5432F), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp), color = Color.White, fontFamily = Body,
                                fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 18.sp)
                        }
                        Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center) {
                            repeat(count) { Image(pictures.getValue(pack.picture), null, Modifier.weight(1f).fillMaxHeight()) }
                        }
                        Text(moneyText(pack.price), Modifier.background(Color(0xFFFFE36B), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp), color = Ink, fontFamily = Body,
                            fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 23.sp, maxLines = 1)
                    }
                }
            }
        }

    @Composable
    private fun Paper(shake: Float, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier) =
        Box(modifier, Alignment.Center) {
            Column(Modifier.widthIn(max = 380.dp).fillMaxWidth().drawBehind {
                // Paper with teeth where the till cut it.
                val tooth = 9.dp.toPx()
                drawRect(Color.White, Offset(0f, tooth), Size(size.width, size.height - tooth * 2))
                val teeth = Path()
                var x = 0f
                while (x < size.width) {
                    val end = minOf(x + tooth * 2, size.width)
                    teeth.moveTo(x, tooth); teeth.lineTo((x + end) / 2, 0f); teeth.lineTo(end, tooth); teeth.close()
                    teeth.moveTo(x, size.height - tooth); teeth.lineTo((x + end) / 2, size.height); teeth.lineTo(end, size.height - tooth); teeth.close()
                    x = end
                }
                drawPath(teeth, Color.White)
            }.padding(horizontal = 14.dp, vertical = 16.dp).testTag("receipt")) {
                charges.forEachIndexed { i, charge ->
                    val seen = charge in found
                    val lit = hint.visible && !solved && charge.mistake != null && !seen && charges.first { it.mistake != null && it !in found } == charge
                    Row(Modifier.fillMaxWidth().graphicsLayer { if (wrong == charge) translationX = sin(shake * 22f) * 10.dp.toPx() * shake }
                        .answerClick(enabled = !solved, onPreview = { reader.preview(charge.reading) }) {
                            val before = found.size
                            val result = mark(charge)
                            if (result == null && found.size > before) reader.preview((found.last().mistake ?: Mistake.TWICE).reading)
                            result?.let(answer)
                        }.background(if (seen) Color(0xFFFFE1DC) else if (lit) Color(0xFFFFE9B8) else Color.Transparent, RoundedCornerShape(8.dp))
                        .border(if (seen) 3.dp else 0.dp, if (seen) Color(0xFFD33A44) else Color.Transparent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp).testTag("charge-$i"), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(charge.name.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp, maxLines = 1)
                            if (seen) Text(charge.mistake!!.reading.text, color = Color(0xFFB53A24), fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp)
                        }
                        Text(moneyText(charge.amount), color = if (seen) Color(0xFFB53A24) else Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, lineHeight = 23.sp,
                            textDecoration = if (seen) TextDecoration.LineThrough else null)
                        if (seen && charge.right > 0) Text(moneyText(charge.right), Modifier.padding(start = 8.dp), color = Color(0xFF2E8B45), fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp, lineHeight = 23.sp)
                    }
                }
                val sum = altogether + moneyReading(total)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).drawBehind { drawLine(Color(0xFF9AA3AD), Offset.Zero, Offset(size.width, 0f), 2.dp.toPx()) }
                    .answerClick(onPreview = { reader.preview(sum) }) { reader.preview(sum) }.padding(horizontal = 8.dp, vertical = 7.dp).testTag("sum"), Arrangement.SpaceBetween) {
                    for (text in listOf(altogether.text, moneyText(total))) Text(text, color = if (solved) Color(0xFF2E8B45) else Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp, lineHeight = 25.sp)
                }
            }
        }

    companion object {
        private val sold = mapOf(Product.BREAD to 8, Product.MILK to 7, Product.CORN to 13, Product.PASTA to 6, Product.RICE to 9, Product.JUICE to 12, Product.SOAP to 5, Product.NOTEBOOK to 10,
            Product.ALMONDS to 21, Product.SOCKS to 15, Product.APPLE to 3, Product.PENCIL to 4)

        fun deal(size: Int, mistakes: Int, random: Random): ReceiptRound {
            val names = sold.keys.shuffled(random)
            val offer = if (mistakes > 1) (if (random.nextBoolean()) DealKind.ONE_FREE else DealKind.HALF) else null
            val goods = names.take(size).mapIndexed { i, product ->
                val price = sold.getValue(product) * 100 + if (mistakes > 1) listOf(0, 50, 90).random(random) else 0
                if (i == 0 && offer != null) Pack(product, 1, sold.getValue(product) * 200, Deal(offer)) to 2 else Pack(product, 1, price) to 1
            }
            val kinds = (listOf(Mistake.TWICE, Mistake.PRICE, Mistake.STRANGE) + if (offer != null) listOf(Mistake.DEAL) else emptyList()).shuffled(random).take(mistakes)
            // The deal is on the first thing, a wrong price is on the second and the third is charged twice.
            val charges = goods.flatMapIndexed { i, (pack, count) ->
                val right = pack.cost(count)
                val line = when {
                    i == 0 && Mistake.DEAL in kinds -> Charge(pack.product, count, pack.price * count, right, Mistake.DEAL)
                    i == 1 && Mistake.PRICE in kinds -> Charge(pack.product, count, right + listOf(200, 300, 500).random(random), right, Mistake.PRICE)
                    else -> Charge(pack.product, count, right, right)
                }
                if (i == 2 && Mistake.TWICE in kinds) listOf(line, Charge(pack.product, count, right, 0, Mistake.TWICE)) else listOf(line)
            }.toMutableList()
            if (Mistake.STRANGE in kinds) {
                val product = names[size]
                charges.add((0..charges.size).random(random), Charge(product, 1, sold.getValue(product) * 100, 0, Mistake.STRANGE))
            }
            return ReceiptRound(goods.shuffled(random), charges.shuffled(random))
        }
    }
}
