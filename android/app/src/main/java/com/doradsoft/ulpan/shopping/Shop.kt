package com.doradsoft.ulpan.shopping

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.money.moneyReading
import com.doradsoft.ulpan.money.moneyText
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.maleCount
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

internal enum class Measure { GRAMS, LITERS, UNITS }

/** What the shop sells. Keep in sync with SwiftUI. */
internal enum class Product(val reading: Reading, val picture: String, val measure: Measure = Measure.UNITS) {
    PASTA(Reading("פס|טה", "pˈas|ta"), "pasta", Measure.GRAMS),
    RICE(Reading("או|רז", "ʔˈo|ʁez"), "rice", Measure.GRAMS),
    ALMONDS(Reading("שק|דים", "ʃke|dˈim"), "almonds", Measure.GRAMS),
    JUICE(Reading("מיץ", "mˈits"), "juice_bottle", Measure.LITERS),
    YOGURT(Reading("יו|גורט", "jˈo|ɡuʁt"), "yogurt_cup"),
    SOCKS(Reading("גר|ב|יים", "ɡaʁ|bˈa|jim"), "socks"),
    SOAP(Reading("ס|בון", "sa|bˈon"), "soap"),
    NOTEBOOK(Reading("מח|ב|רת", "maχ|bˈe|ʁet"), "notebook"),
    SNACK(Reading("ח|טיף", "χa|tˈif"), "snack"),
    BREAD(Reading("ל|חם", "lˈe|χem"), "bread"),
    MILK(Reading("ח|לב", "χa|lˈav"), "milk_carton"),
    CORN(Reading("תי|רס", "tˈi|ʁas"), "corn"),
    STRAWBERRY(Reading("תות", "tˈut"), "strawberry"),
    GRAPES(Reading("ע|נ|בים", "ʔa|na|vˈim"), "grapes"),
    APPLE(Reading("ת|פו|ח", "ta|pˈu|aχ"), "apple"),
    PENCIL(Reading("עי|פ|רון", "ʔi|pa|ʁˈon"), "pencil"),
}

internal enum class DealKind { PLAIN, ONE_FREE, HALF, PAIR, PERCENT, OFF }

private val percents = mapOf(20 to "ʔesʁˈim,ʔaχuzˈej,hanaχˈa", 25 to "ʔesʁˈim,veχamiʃˈa,ʔaχuzˈej,hanaχˈa", 30 to "ʃloʃˈim,ʔaχuzˈej,hanaχˈa")
private val halfPrice = Reading("ה|ש|ני ב|ח|צי מ|חיר", "ha|ʃe|nˈi ba|χa|tsˈi me|χˈiʁ")

/** An offer on one package. [value] is the price of a pair, the percents or the agorot that go down. */
internal class Deal(val kind: DealKind, val value: Int = 0) {
    /** The price of [count] packages that cost [price] each. */
    fun cost(price: Int, count: Int): Int = when (kind) {
        DealKind.PLAIN -> price * count
        DealKind.ONE_FREE -> price * ((count + 1) / 2)
        DealKind.HALF -> price * count - count / 2 * price / 2
        DealKind.PAIR -> count / 2 * value + count % 2 * price
        DealKind.PERCENT -> price * count * (100 - value) / 100
        DealKind.OFF -> (price - value) * count
    }

    val reading: Reading? = when (kind) {
        DealKind.PLAIN -> null
        DealKind.ONE_FREE -> Reading("1+1", "ʔeχˈad,plˈus,ʔeχˈad")
        DealKind.HALF -> halfPrice
        DealKind.PAIR -> Reading("2\u00a0ב־${moneyText(value)}", "ʃnˈajim,be" + maleCount(value / 100, "ʃˈekel", "ʃkalˈim"))
        DealKind.PERCENT -> Reading("$value%\u00a0הנחה", percents.getValue(value))
        DealKind.OFF -> Reading("${moneyText(value)}\u00a0הנחה", maleCount(value / 100, "ʃˈekel", "ʃkalˈim") + ",hanaχˈa")
    }
}

/** An amount of a product: grams, liters or units. */
internal fun amountReading(measure: Measure, n: Int): Reading = when (measure) {
    Measure.GRAMS -> when (n) {
        1000 -> Reading("1\u00a0ק״ג", "kˈilo,ʔeχˈad")
        1500 -> Reading("1.5\u00a0ק״ג", "kˈilo,vaχˈetsi")
        2000 -> Reading("2\u00a0ק״ג", "ʃnˈej,kˈilo")
        3000 -> Reading("3\u00a0ק״ג", "ʃloʃˈa,kˈilo")
        else -> Reading("$n\u00a0גרם", maleCount(n, "ɡʁˈam", "ɡʁˈam"))
    }
    Measure.LITERS -> Reading("$n\u00a0ליטר", maleCount(n, "lˈiteʁ", "lˈiteʁ"))
    Measure.UNITS -> Reading("$n\u00a0יחידות", listOf("ʃtˈej", "ʃalˈoʃ", "ʔˈaʁba", "χamˈeʃ", "ʃˈeʃ")[n - 2] + ",jeχidˈot")
}

/** One package on the shelf, with its amount and its price tag. */
internal class Pack(val product: Product, val amount: Int, val price: Int, val deal: Deal = Deal(DealKind.PLAIN)) {
    val picture get() = if (product == Product.YOGURT && amount == 4) "yogurt_four" else product.picture
    val size: Reading? get() = if (product.measure == Measure.UNITS && amount == 1) null else amountReading(product.measure, amount)
    val reading: Reading get() = listOfNotNull(product.reading, size, moneyReading(price), deal.reading).reduce { a, b -> a + b }
    fun cost(count: Int) = deal.cost(price, count)

    /** The price of 100 grams, a liter or one unit when two are bought, for the tag that turns over at the end. */
    val unitPrice: Int get() = cost(2) * (if (product.measure == Measure.GRAMS) 100 else 1) / (amount * 2)
    val unitText: String get() = when (product.measure) {
        Measure.GRAMS -> "${moneyText(unitPrice)} ל־100\u00a0גרם"
        Measure.LITERS -> "${moneyText(unitPrice)} לליטר"
        Measure.UNITS -> "${moneyText(unitPrice)} ליחידה"
    }
}

/** A line of the shopping list. */
internal class Need(val product: Product, val amount: Int) {
    val reading: Reading get() = product.reading + amountReading(product.measure, amount)
}

/** The cheapest way to fill the whole list, as a count for every pack. With the same price, fewer packs are better. */
internal fun cheapest(list: List<Need>, packs: List<Pack>): List<Int> {
    val best = IntArray(packs.size)
    for (need in list) {
        val places = packs.indices.filter { packs[it].product == need.product }
        var price = Int.MAX_VALUE
        var size = 0
        fun fill(at: Int, left: Int, paid: Int, counts: List<Int>) {
            if (left <= 0) {
                val all = counts.sum()
                if (paid < price || paid == price && all < size) {
                    price = paid
                    size = all
                    places.forEachIndexed { i, place -> best[place] = counts.getOrElse(i) { 0 } }
                }
                return
            }
            if (at == places.size) return
            val pack = packs[places[at]]
            for (count in 0..(left + pack.amount - 1) / pack.amount) fill(at + 1, left - count * pack.amount, paid + pack.cost(count), counts + count)
        }
        fill(0, need.amount, 0, emptyList())
    }
    return best.toList()
}

private fun shekels(n: Int) = n * 100

internal fun shoppingRounds(level: Difficulty, random: Random): List<Challenge> {
    fun shop(needs: List<Need>, vararg packs: Pack) =
        ShopRound(needs, packs.toList().groupBy { it.product }.values.flatMap { it.shuffled(random) })
    fun one(product: Product, amount: Int, vararg packs: Pack) = shop(listOf(Need(product, amount)), *packs)
    // The bigger package is sometimes cheaper, and sometimes not.
    val pasta = listOf(Pack(Product.PASTA, 500, shekels(6)), Pack(Product.PASTA, 1000, shekels(11)))
    val juice = listOf(Pack(Product.JUICE, 1, shekels(7)), Pack(Product.JUICE, 2, shekels(15)))
    val yogurt = listOf(Pack(Product.YOGURT, 1, shekels(4)), Pack(Product.YOGURT, 4, shekels(14)))
    val rice = listOf(Pack(Product.RICE, 500, shekels(5)), Pack(Product.RICE, 1000, shekels(8)), Pack(Product.RICE, 2000, shekels(18)))
    val almonds = listOf(Pack(Product.ALMONDS, 250, shekels(10)), Pack(Product.ALMONDS, 400, shekels(18)), Pack(Product.ALMONDS, 500, shekels(21)))
    return if (level == Difficulty.TEEN) {
        val socks = one(Product.SOCKS, 3, Pack(Product.SOCKS, 1, shekels(20), Deal(DealKind.ONE_FREE)), Pack(Product.SOCKS, 1, shekels(12)))
        val soap = one(Product.SOAP, 2, Pack(Product.SOAP, 1, shekels(12), Deal(DealKind.HALF)), Pack(Product.SOAP, 1, shekels(12), Deal(DealKind.PERCENT, 30)))
        val snack = one(Product.SNACK, 2, Pack(Product.SNACK, 1, shekels(13), Deal(DealKind.PAIR, shekels(24))), Pack(Product.SNACK, 1, shekels(11)))
        val book = one(Product.NOTEBOOK, 2, Pack(Product.NOTEBOOK, 1, shekels(20), Deal(DealKind.PERCENT, 25)), Pack(Product.NOTEBOOK, 1, shekels(20), Deal(DealKind.OFF, shekels(4))),
            Pack(Product.NOTEBOOK, 1, shekels(22), Deal(DealKind.HALF)))
        val deals = listOf(socks, soap, snack, book).shuffled(random)
        val first = if (random.nextBoolean()) one(Product.ALMONDS, listOf(750, 1000).random(random), *almonds.toTypedArray()) else one(Product.RICE, 3000, *rice.toTypedArray())
        val second = listOf(shop(listOf(Need(Product.JUICE, 3), Need(Product.SOAP, 2)), *juice.toTypedArray(), Pack(Product.SOAP, 1, shekels(8), Deal(DealKind.HALF)), Pack(Product.SOAP, 1, shekels(7))),
            shop(listOf(Need(Product.YOGURT, 6), Need(Product.SNACK, 3)), *yogurt.toTypedArray(), Pack(Product.SNACK, 1, shekels(8), Deal(DealKind.ONE_FREE)), Pack(Product.SNACK, 1, shekels(6)))).random(random)
        listOf(first, deals[0], MealRound.deal(5, 1, random), deals[1], ReceiptRound.deal(5, 2, random), second)
    } else listOf(
        if (random.nextBoolean()) one(Product.PASTA, listOf(1000, 1500, 2000).random(random), *pasta.toTypedArray())
        else one(Product.YOGURT, listOf(4, 5, 6).random(random), *yogurt.toTypedArray()),
        one(Product.JUICE, listOf(2, 4).random(random), *juice.toTypedArray()),
        MealRound.deal(4, 0, random),
        shop(listOf(Need(Product.RICE, listOf(1000, 1500, 2000).random(random)), Need(Product.SOAP, 2)), *rice.take(2).toTypedArray(), Pack(Product.SOAP, 1, shekels(9)), Pack(Product.SOAP, 1, shekels(6))),
        ReceiptRound.deal(4, 1, random),
    )
}
