package com.doradsoft.ulpan.money

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.sin
import kotlin.random.Random

internal enum class MoneyTask(val question: Reading, val source: String) {
    /** The machine of BABY takes the one coin with its number. */
    MACHINE(Reading("אי|זה מט|ב|ע מת|אים ל|מס|פר?", "ʔˈej|ze mat|bˈe|a mat|ʔˈim la|mis|pˈaʁ"), "הכניסו מטבע וקבלו הפתעה"),
    PAY(Reading("של|מו ב|דיוק את ה|מ|חיר", "ʃal|mˈu be|dijˈuk ʔˈet ha|me|χˈiʁ"), "הקישו על מטבע במגש כדי להחזיר אותו לקופה"),
    BREAK(Reading("פר|טו ל|כ|סף ק|טן", "piʁ|tˈu le|χˈe|sef ka|tˈan"), "אותו סכום, ביותר מטבעות"),
    CHANGE(Reading("הח|זי|רו ל|ל|קו|ח עו|דף", "haχ|zˈi|ʁu la|la|kˈo|aχ ʔˈo|def"), "כמה כסף צריך לחזור אליו?"),
    FEWEST(Reading("של|מו ב|כ|מה ש|פ|חות מט|ב|עות ו|שט|רות", "ʃal|mˈu be|χa|mˈa ʃe|pa|χˈot mat|be|ʔˈot u|ʃta|ʁˈot"), "התחילו מהגדולים"),
}

/** Something on the counter, with its price in agorot. */
internal class Goods(val id: String, val price: Int) {
    val picture get() = "object_$id"
}

/** "The apple costs", for everything that is sold. */
private val costs = mapOf(
    "apple" to Reading("ה|ת|פו|ח עו|לה", "ha|ta|pˈu|aχ ʔo|lˈe"),
    "candy" to Reading("ה|סוכ|ר|יה עו|לה", "ha|suk|ʁi|jˈa ʔo|lˈa"),
    "pencil" to Reading("ה|עי|פ|רון עו|לה", "ha|ʔi|pa|ʁˈon ʔo|lˈe"),
    "cookie" to Reading("ה|עו|גי|יה עו|לה", "ha|ʔu|ɡi|jˈa ʔo|lˈa"),
    "balloon" to Reading("ה|ב|לון עו|לה", "ha|ba|lˈon ʔo|lˈe"),
    "banana" to Reading("ה|ב|נ|נה עו|לה", "ha|ba|nˈa|na ʔo|lˈa"),
    "lemon" to Reading("ה|לי|מון עו|לה", "ha|li|mˈon ʔo|lˈe"),
    "strawberry" to Reading("ה|תות עו|לה", "ha|tˈut ʔo|lˈe"),
    "egg" to Reading("ה|בי|צה עו|לה", "ha|bej|tsˈa ʔo|lˈa"),
    "flower" to Reading("ה|פ|רח עו|לה", "ha|pˈe|ʁaχ ʔo|lˈe"),
    "carrot" to Reading("ה|ג|זר עו|לה", "ha|ɡˈe|zeʁ ʔo|lˈe"),
    "book" to Reading("ה|ס|פר עו|לה", "ha|sˈe|feʁ ʔo|lˈe"),
    "umbrella" to Reading("ה|מט|רי|יה עו|לה", "ha|mit|ʁi|jˈa ʔo|lˈa"),
    "hammer" to Reading("ה|פ|טיש עו|לה", "ha|pa|tˈiʃ ʔo|lˈe"),
    "socks" to Reading("ה|גר|ב|יים עו|לים", "ha|ɡaʁ|bˈa|jim ʔo|lˈim"),
    "drum" to Reading("ה|תוף עו|לה", "ha|tˈof ʔo|lˈe"),
    "scissors" to Reading("ה|מס|פ|ר|יים עו|לים", "ha|mis|pa|ʁˈa|jim ʔo|lˈim"),
    "bell" to Reading("ה|פ|ע|מון עו|לה", "ha|pa|ʔa|mˈon ʔo|lˈe"),
    "jug" to Reading("ה|כד עו|לה", "ha|kˈad ʔo|lˈe"),
    "bouquet" to Reading("ה|זר עו|לה", "ha|zˈeʁ ʔo|lˈe"),
    "pants" to Reading("ה|מכ|נ|ס|יים עו|לים", "ha|miχ|na|sˈa|jim ʔo|lˈim"),
    "corn" to Reading("ה|תי|רס עו|לה", "ha|tˈi|ʁas ʔo|lˈe"),
    "grapes" to Reading("ה|ע|נ|בים עו|לים", "ha|ʔa|na|vˈim ʔo|lˈim"),
    "coat" to Reading("ה|מ|עיל עו|לה", "ha|me|ʔˈil ʔo|lˈe"),
    "glasses" to Reading("ה|מש|ק|פ|יים עו|לים", "ha|miʃ|ka|fˈa|jim ʔo|lˈim"),
    "clock" to Reading("ה|ש|עון עו|לה", "ha|ʃa|ʔˈon ʔo|lˈe"),
)
private val altogether = Reading("ב|י|חד", "be|jˈa|χad")
private val customerPaid = Reading("ה|ל|קו|ח שי|לם", "ha|la|kˈo|aχ ʃi|lˈem")
private val giveBack = Reading("יש ל|הח|זיר לו", "jˈeʃ le|haχ|zˈiʁ lˈo")
private val breakThis = Reading("פר|טו", "piʁ|tˈu")
private val fewerPieces = Reading("אפ|שר ב|פ|חות", "ʔef|ʃˈaʁ be|fa|χˈot")

/** One line of the bill: a label and its amount. */
internal class BillLine(val label: Reading, val amount: Int) {
    val reading = moneyReading(amount).let { money ->
        fun marked(text: String, parts: List<IntRange>) = parts.withIndex().joinToString("") { (i, part) ->
            (if (i == 0) "" else if (parts[i - 1].last + 1 == part.first) "|" else " ") + text.substring(part)
        }
        Reading("${marked(label.text, label.syllables)} ${money.text}", "${marked(label.ipa, label.sounds)} ${money.ipa}")
    }
}

private val littleGoods = listOf("apple", "candy", "pencil", "cookie", "balloon", "banana", "lemon", "strawberry", "egg", "flower", "carrot")
private val bigGoods = listOf("book", "umbrella", "hammer", "socks", "drum", "scissors", "bell", "jug", "bouquet", "pants", "corn", "grapes")
private val largeGoods = listOf("coat", "glasses", "drum", "umbrella", "clock", "pants")
private val toys = listOf("balloon", "drum", "car", "rocket", "boat", "bell", "train", "crown", "elephant", "duck", "ring")

internal fun moneyRounds(level: Difficulty, random: Random): List<MoneyRound> {
    fun pick(from: List<String>, prices: List<Int>) = from.shuffled(random).zip(prices, ::Goods)
    return when (level) {
        Difficulty.BABY -> {
            val gifts = toys.shuffled(random)
            listOf(100, 200, 500, 1000).shuffled(random).mapIndexed { i, coin ->
                val others = (listOf(100, 200, 500, 1000) - coin).shuffled(random).take(minOf(i + 1, 3))
                MoneyRound(MoneyTask.MACHINE, listOf(Goods(gifts[i], coin)), 0, (others + coin).shuffled(random))
            }
        }
        Difficulty.LITTLE -> {
            // Sums that no single coin pays.
            val sums = listOf(300, 400, 600, 700, 800, 900).shuffled(random).take(3)
            val items = pick(littleGoods, sums)
            val drawer = listOf(100, 200, 500, 1000)
            listOf(MoneyRound(MoneyTask.PAY, items.take(1), 0, drawer.take(3)),
                MoneyRound(MoneyTask.BREAK, emptyList(), listOf(200, 500, 1000).random(random), drawer.take(3)),
                MoneyRound(MoneyTask.PAY, items.subList(1, 2), 0, drawer),
                MoneyRound(MoneyTask.CHANGE, pick(littleGoods - items.map { it.id }.toSet(), listOf((3..9).random(random) * 100)), 1000, drawer.take(3)))
        }
        Difficulty.BIG -> {
            val half = (3..9).random(random) * 100 + 50
            val pay = (21..98).filter { it % 10 != 0 }.random(random) * 100
            val item = pick(bigGoods, listOf(half, pay))
            val drawer = listOf(50, 100, 200, 500, 1000, 2000, 5000)
            val change = listOf(2000 to (11..18), 5000 to (21..44), 10_000 to (52..89)).shuffled(random).take(2).sortedBy { it.first }
            listOf(MoneyRound(MoneyTask.PAY, item.take(1), 0, drawer.take(5)),
                MoneyRound(MoneyTask.BREAK, emptyList(), listOf(100, 2000, 5000, 10_000).random(random), drawer)) +
                change.map { (paid, prices) ->
                    val price = prices.filter { it % 10 != 0 }.random(random) * 100
                    MoneyRound(MoneyTask.CHANGE, pick(bigGoods - item.map { it.id }.toSet(), listOf(price)), paid, drawer.dropLast(1))
                } + MoneyRound(MoneyTask.PAY, item.drop(1), 0, drawer)
        }
        Difficulty.TEEN -> {
            fun agorot(shekels: IntRange) = shekels.random(random) * 100 + listOf(10, 20, 30, 40, 60, 70, 80, 90).random(random)
            val drawer = cash.dropLast(1)
            val names = bigGoods.shuffled(random)
            val pair = listOf(Goods(names[0], agorot(12..18)), Goods(names[1], agorot(5..19)))
            val bag = listOf(Goods(names[2], (12..19).random(random) * 100), Goods(names[3], (15..29).random(random) * 100),
                Goods(names[4], (11..24).random(random) * 100 + 50))
            val exact = (71..199).filter { it % 10 != 0 && fewest(it * 100).size in 4..6 }.random(random) * 100
            listOf(MoneyRound(MoneyTask.CHANGE, listOf(Goods(names[5], agorot(2..8))), 1000, drawer.take(6)),
                MoneyRound(MoneyTask.FEWEST, listOf(Goods(largeGoods.shuffled(random).first { it !in names.take(6) }, exact)), 0, cash),
                MoneyRound(MoneyTask.CHANGE, pair, 5000, drawer),
                MoneyRound(MoneyTask.CHANGE, bag, 10_000, drawer))
        }
    }.map { round -> round.also { it.counts = level == Difficulty.LITTLE || level == Difficulty.BIG } }
}

/** [paid] is what the customer gave, or the money to break. [drawer] holds the pieces the player can use, without limit. */
internal class MoneyRound(val task: MoneyTask, val goods: List<Goods>, val paid: Int, drawer: List<Int>) : Challenge {
    val drawer = if (task == MoneyTask.BREAK) drawer.filter { it < paid } else drawer
    val price = goods.sumOf { it.price }
    /** What the tray has to hold. */
    val target = when (task) {
        MoneyTask.BREAK -> paid
        MoneyTask.CHANGE -> paid - price
        else -> price
    }
    /** The deal in order: what each thing costs, what the customer paid and what goes back. */
    val bill = when (task) {
        MoneyTask.MACHINE -> emptyList()
        MoneyTask.BREAK -> listOf(BillLine(breakThis, paid))
        else -> goods.map { BillLine(costs.getValue(it.id), it.price) } +
            (if (goods.size > 1) listOf(BillLine(altogether, price)) else emptyList()) +
            (if (task == MoneyTask.CHANGE) listOf(BillLine(customerPaid, paid), BillLine(giveBack, target)) else emptyList())
    }
    /** Whether the sum on the tray is always shown. It also shows when the tray holds too much. */
    internal var counts = false

    override val question = task.question
    override val source = task.source
    override val autoReadings = if (task == MoneyTask.MACHINE) listOf(moneyReading(target)) else bill.map { it.reading }
    override val readings get() = drawer.map(::moneyReading)
    override val completionReading get() = moneyReading(target)
    override val missReading get() = missed?.let(::moneyReading) ?: fewerPieces.takeIf { task == MoneyTask.FEWEST }
    override val varietyKey get() = "$task:$paid:${goods.joinToString(",") { "${it.id}${it.price}" }}"
    override val hint = TimedHint(6000)
    override val minimumHeight = if (task == MoneyTask.MACHINE) 520.dp else 640.dp

    internal var tray by mutableStateOf(emptyList<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    val sum get() = tray.sum()

    /** Puts a piece on the tray. The machine answers false for another coin than its own. */
    internal fun put(value: Int): Boolean? {
        if (value !in drawer || tray.size >= TRAY_ROOM) return null
        hint.dismiss()
        if (task == MoneyTask.MACHINE) {
            if (tray.isNotEmpty()) return null
            if (value != target) {
                missed = value
                attempt++
                return false
            }
            missed = null
        }
        tray = tray + value
        return settled()
    }

    internal fun takeBack(place: Int): Boolean? {
        if (place !in tray.indices) return null
        hint.dismiss()
        tray = tray.filterIndexed { i, _ -> i != place }
        return settled()
    }

    /** The round ends by itself on the right sum. Every combination counts, except when the task asks for the fewest pieces. */
    private fun settled(): Boolean? {
        if (sum != target) return null
        val right = task != MoneyTask.FEWEST || tray.size == fewest(target).size
        if (!right) attempt++
        return right
    }

    /** The next piece of the shortest way to the target, or null when the tray holds too much. */
    internal val nextPiece: Int?
        get() {
            val rest = target - sum
            return drawer.filter { it <= rest }.maxOrNull()
        }

    override fun onNumber(index: Int): Boolean? = drawer.getOrNull(index)?.let(::put)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember {
            val names = goods.map { it.picture } + if (task == MoneyTask.MACHINE) toys.map { "object_$it" } else emptyList()
            names.distinct().associateWith { checkNotNull(assets.illustration(it)) { it } }
        }
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        fun insert(value: Int) {
            val before = tray.size
            val result = put(value)
            if (result == null && tray.size > before) reader.preview(moneyReading(value))
            result?.let(answer)
        }
        val next = if (hint.visible) (if (task == MoneyTask.MACHINE) target else nextPiece) else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
            if (task == MoneyTask.MACHINE) {
                Machine(pictures, solved, next != null, Modifier.weight(1f))
            } else {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1.35f)) {
                    // The bill stands beside the counter on a wide screen, and under it on a phone.
                    if (maxWidth > 560.dp) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bill(reader, Modifier.width(270.dp).fillMaxHeight())
                        Counter(pictures, reader, Modifier.weight(1f))
                    } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Counter(pictures, reader, Modifier.weight(1f))
                        Bill(reader, Modifier.fillMaxWidth())
                    }
                }
                Tray(solved, reader, shake.value, Modifier.weight(0.75f)) { place -> takeBack(place)?.let(answer) }
            }
            if (!solved) Drawer(next, shake.value, reader, ::insert)
        }
    }

    @Composable
    private fun Machine(pictures: Map<String, ImageBitmap>, solved: Boolean, lit: Boolean, modifier: Modifier) {
        val fall = remember { Animatable(if (solved) 1f else 0f) }
        LaunchedEffect(solved) { if (solved) fall.animateTo(1f, tween(900, easing = BounceEasing)) }
        BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFF1D6)).testTag("machine"), Alignment.Center) {
            val height = minOf(maxHeight, maxWidth * 1.35f) * 0.97f
            val width = height * 0.72f
            Box(Modifier.size(width, height)) {
                Canvas(Modifier.fillMaxSize()) { machine(lit) }
                val spots = listOf(-0.22f to 0.36f, 0.0f to 0.41f, 0.22f to 0.36f, -0.12f to 0.25f, 0.12f to 0.25f)
                val inside = remember { toys.map { "object_$it" }.filter { it != goods[0].picture }.shuffled(Random(target)).take(spots.size) }
                for ((spot, toy) in spots.zip(inside)) Image(pictures.getValue(toy), null,
                    Modifier.align(Alignment.TopCenter).absoluteOffset(width * spot.first, height * spot.second - width * 0.1f).size(width * 0.2f))
                Text("${target / 100}", Modifier.align(Alignment.TopCenter).absoluteOffset(-width * 0.06f, height * 0.575f)
                    .background(Paper, RoundedCornerShape(12.dp)).padding(horizontal = width * 0.07f), color = Ink, fontFamily = Body,
                    fontWeight = FontWeight.ExtraBold, fontSize = (width.value * 0.2f).sp, lineHeight = (width.value * 0.24f).sp)
                if (solved) Image(pictures.getValue(goods[0].picture), null, Modifier.align(Alignment.TopCenter)
                    .offset(0.dp, height * (0.4f + 0.36f * fall.value)).size(width * 0.34f))
            }
        }
    }

    /** The deal, line after line. A tap or a hold reads a line. */
    @Composable
    private fun Bill(reader: BoardReader<Reading>, modifier: Modifier) {
        val size = if (bill.size > 4) 17.sp else 21.sp
        Column(modifier.background(Paper, RoundedCornerShape(18.dp)).border(2.dp, Color(0xFFE79D13), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp).testTag("bill"), Arrangement.SpaceEvenly) {
            bill.forEachIndexed { i, line ->
                val last = task == MoneyTask.CHANGE && i == bill.lastIndex
                Row(Modifier.fillMaxWidth().answerClick(onPreview = { reader.preview(line.reading) }) { reader.preview(line.reading) }
                    .testTag("bill-$i"), Arrangement.SpaceBetween) {
                    for (text in listOf(line.label.text, moneyText(line.amount))) Text(text, color = if (last) Color(0xFFB53A24) else Ink,
                        fontFamily = Body, fontWeight = if (last) FontWeight.ExtraBold else FontWeight.Bold, fontSize = size, maxLines = 1)
                }
            }
        }
    }

    /** What is sold and, when the player is the cashier, what the customer gave. */
    @Composable
    private fun Counter(pictures: Map<String, ImageBitmap>, reader: BoardReader<Reading>, modifier: Modifier) {
        BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).testTag("counter")) {
            Canvas(Modifier.fillMaxSize()) { shop() }
            val groups = goods.size + if (paid > 0) 1 else 0
            val side = minOf(maxHeight * 0.52f, maxWidth / groups * 0.7f, 150.dp)
            Row(Modifier.fillMaxSize().padding(bottom = maxHeight * 0.1f), Arrangement.SpaceEvenly, Alignment.Bottom) {
                for (item in goods) {
                    Column(Modifier.answerClick(onPreview = { reader.preview(moneyReading(item.price)) }) { reader.preview(moneyReading(item.price)) }
                        .testTag("goods-${item.id}"), horizontalAlignment = Alignment.CenterHorizontally) {
                        Tag(moneyText(item.price))
                        Image(pictures.getValue(item.picture), null, Modifier.size(side))
                    }
                }
                if (paid > 0) Column(Modifier.answerClick(onPreview = { reader.preview(moneyReading(paid)) }) { reader.preview(moneyReading(paid)) }
                    .testTag("paid"), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (task == MoneyTask.CHANGE) Tag("הלקוח שילם", small = true)
                    MoneyPiece(paid, side * 0.74f, Modifier.padding(vertical = side * 0.12f))
                }
            }
        }
    }

    @Composable
    private fun Tag(text: String, small: Boolean = false) {
        Text(text, Modifier.background(Paper, RoundedCornerShape(10.dp)).border(2.dp, Color(0xFFE79D13), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp), color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
            fontSize = if (small) 15.sp else 22.sp, maxLines = 1)
    }

    /** The money that the player hands over. A tap puts a piece back. */
    @Composable
    private fun Tray(solved: Boolean, reader: BoardReader<Reading>, shake: Float, modifier: Modifier, back: (Int) -> Unit) {
        val pieces = if (solved && tray.isEmpty()) fewest(target) else tray
        BoxWithConstraints(modifier.fillMaxWidth().graphicsLayer { translationX = sin(shake * 22f) * 8.dp.toPx() * shake }
            .background(Color(0xFF8A5B36), RoundedCornerShape(22.dp)).padding(5.dp).background(Color(0xFF2F6F62), RoundedCornerShape(18.dp))
            .testTag("tray"), Alignment.Center) {
            val unit = minOf(maxHeight * (if (pieces.size > 4) 0.42f else 0.7f), if (maxWidth < 500.dp) 64.dp else 84.dp)
            if (pieces.isEmpty()) Text("העבירו לכאן כסף", color = Color(0xFFB9DDD2), fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            FlowRow(Modifier.padding(horizontal = 8.dp).padding(end = 76.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                pieces.forEachIndexed { place, value ->
                    val drop = remember(place, value) { Animatable(if (solved) 1f else 0.5f) }
                    LaunchedEffect(place, value) { drop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 380f)) }
                    Box(Modifier.graphicsLayer { scaleX = drop.value; scaleY = drop.value }
                        .answerClick(enabled = !solved, onPreview = { reader.preview(moneyReading(value)) }) { back(place) }
                        .testTag("placed-$place").semantics { contentDescription = moneyText(value) }) { MoneyPiece(value, unit) }
                }
            }
            if (pieces.isNotEmpty() && (solved || counts || sum > target)) Text(moneyText(pieces.sum()), Modifier.align(Alignment.CenterEnd)
                .padding(end = 8.dp).background(Paper, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp).testTag("tray-sum"),
                color = if (sum > target) Color(0xFFB53A24) else Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1)
        }
    }

    /** The till. A tap or a drag upwards moves a piece from its compartment. */
    @Composable
    private fun Drawer(next: Int?, shake: Float, reader: BoardReader<Reading>, insert: (Int) -> Unit) {
        Column(Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFF5B6673), RoundedCornerShape(20.dp)).padding(8.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
                val columns = if (drawer.size > 5 && maxWidth < 560.dp) (drawer.size + 1) / 2 else drawer.size
                val cell = minOf((maxWidth - 6.dp * (columns - 1)) / columns, 104.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    for (line in drawer.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (value in line) Compartment(value, cell, value == next, if (value == missed) shake else 0f, reader, insert)
                    }
                }
            }
        }
    }

    @Composable
    private fun Compartment(value: Int, cell: Dp, lit: Boolean, shake: Float, reader: BoardReader<Reading>, insert: (Int) -> Unit) {
        var drag by remember { mutableStateOf(Offset.Zero) }
        var held by remember { mutableStateOf(false) }
        val height = minOf(cell, 82.dp) * 0.86f
        Box(
            Modifier.size(cell, height).zIndex(if (held) 1f else 0f)
                .background(Color(0xFF3F4955), RoundedCornerShape(12.dp))
                .border(if (lit) 4.dp else 1.dp, if (lit) Color(0xFFFFC94A) else Color(0xFF7C8896), RoundedCornerShape(12.dp))
                .testTag("cash-$value").pointerInput(value) {
                    detectDragGestures(onDragStart = {
                        held = true
                        reader.preview(moneyReading(value))
                    }, onDragCancel = { held = false; drag = Offset.Zero }, onDragEnd = {
                        val moved = drag.y < -size.height * 0.5f
                        held = false
                        drag = Offset.Zero
                        if (moved) insert(value)
                    }) { change, move ->
                        change.consume()
                        drag += move
                    }
                }.answerClick(onPreview = { reader.preview(moneyReading(value)) }) { insert(value) }
                .semantics { contentDescription = moneyText(value) },
            Alignment.Center,
        ) {
            // The next one in the compartment stays behind while a piece is dragged.
            val unit = minOf(cell * (if (value in notes) 0.55f else 0.8f), height * 0.92f)
            MoneyPiece(value, unit)
            if (held) MoneyPiece(value, unit * 1.12f, Modifier.graphicsLayer { translationX = drag.x; translationY = drag.y })
            else if (shake > 0) MoneyPiece(value, unit, Modifier.graphicsLayer { translationX = sin(shake * 22f) * 10.dp.toPx() * shake })
        }
    }
}

private const val TRAY_ROOM = 12
private val BounceEasing = Easing { t -> if (t < 0.7f) (t / 0.7f) * (t / 0.7f) else 1f - 0.18f * sin((t - 0.7f) / 0.3f * Math.PI.toFloat()) }
