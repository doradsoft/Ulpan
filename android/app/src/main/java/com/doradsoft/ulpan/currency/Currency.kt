package com.doradsoft.ulpan.currency

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.money.MoneyPiece
import com.doradsoft.ulpan.money.moneyReading
import com.doradsoft.ulpan.money.moneyText
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.maleCount
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** The money of six countries. [spoken] is the name in an amount, for those that the player exchanges. Keep in sync with SwiftUI. */
internal enum class Currency(val reading: Reading, val country: Reading, val symbol: String, val code: String, val picture: String, val color: Color, val spoken: String = "") {
    SHEKEL(Reading("ש|קל", "ʃˈe|kel"), Reading("יש|ר|אל", "jis|ʁa|ʔˈel"), "₪", "ILS", "card_israel", Color(0xFF2F78C8)),
    DOLLAR(Reading("דו|לר", "dˈo|laʁ"), Reading("אר|צות הב|רית", "ʔaʁ|tsˈot ha|bʁˈit"), "$", "USD", "card_usa", Color(0xFF4E8F5B), "dˈolaʁ"),
    EURO(Reading("אי|רו", "ʔˈe|ʁo"), Reading("צר|פת", "tsaʁ|fˈat"), "€", "EUR", "card_france", Color(0xFFC77D2E), "ʔˈeʁo"),
    POUND(Reading("לי|רה שטר|לינג", "lˈi|ʁa ʃtˈeʁ|liŋ"), Reading("ב|ריט|ניה", "bʁi|tˈan|ja"), "£", "GBP", "card_britain", Color(0xFF7A5BA8)),
    YEN(Reading("ין", "jˈen"), Reading("י|פן", "ja|pˈan"), "¥", "JPY", "card_japan", Color(0xFFB8465A), "jˈen"),
    FRANC(Reading("פרנק", "fʁˈank"), Reading("שווייץ", "ʃvˈajts"), "Fr", "CHF", "card_switzerland", Color(0xFF2F8C94));

    fun text(n: Int) = "$symbol$n"

    /** An amount in whole units, up to 2999. */
    fun amount(n: Int): Reading = if (this == SHEKEL) moneyReading(n * 100) else Reading(text(n), when {
        n <= 1000 -> maleCount(n, spoken, spoken)
        n % 1000 == 0 -> "ʔalpˈajim,$spoken"
        else -> (if (n < 2000) "ʔˈelef,ve" else "ʔalpˈajim,ve") + maleCount(n % 1000, spoken, spoken)
    })
}

/** One line of the board: how many agorot [per] units cost. A counter buys from the customer for [buy] and sells for [sell]. */
internal class Rate(val currency: Currency, val sell: Int, val buy: Int? = null, val per: Int = 1) {
    fun shekels(n: Int, agorot: Int = sell) = n * agorot / per / 100
    val reading: Reading get() = currency.amount(per) + moneyReading(sell)
}

/** A foreign note is a colored paper with its value and symbol, and not a copy of the real one. */
@Composable
internal fun ForeignNote(currency: Currency, label: String, width: Dp, modifier: Modifier = Modifier) = Box(modifier.size(width, width * 0.56f), Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
        val round = CornerRadius(size.height * 0.14f)
        drawRoundRect(Color(0x33000000), Offset(0f, size.height * 0.04f), size, round)
        drawRoundRect(currency.color, size = size, cornerRadius = round)
        drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(size.width * 0.05f, size.height * 0.1f), Size(size.width * 0.9f, size.height * 0.8f), round, Stroke(size.height * 0.03f))
        drawCircle(Color.White.copy(alpha = 0.2f), size.height * 0.36f, center)
    }
    Text(label, color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = (width.value * if (label.length > 3) 0.22f else 0.3f).sp,
        lineHeight = (width.value * 0.34f).sp, maxLines = 1)
}

/** One coin or note of [value] whole units. */
@Composable
internal fun Piece(currency: Currency, value: Int, width: Dp) {
    if (currency == Currency.SHEKEL) MoneyPiece(value * 100, width * 0.6f) else ForeignNote(currency, currency.text(value), width)
}

/** The dark board of the exchange counter. [lit] shows the column that the hint points at. */
@Composable
internal fun RateBoard(rates: List<Rate>, lit: Boolean?, reader: BoardReader<Reading>, modifier: Modifier) =
    Column(modifier.background(Color(0xFF20242C), RoundedCornerShape(16.dp)).padding(10.dp).testTag("board"), Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
        val two = rates.any { it.buy != null }
        // Three columns are narrow on a phone, and a single rate is the headline of the board.
        val large = if (two) 17.sp else if (rates.size == 1) 27.sp else 20.sp
        @Composable
        fun RowScope.Cell(text: String, bright: Boolean = false, size: androidx.compose.ui.unit.TextUnit = large) = Text(text, Modifier.weight(1f).background(if (bright) Color(0xFFE79D13) else Color(0xFF343A46), RoundedCornerShape(6.dp))
            .padding(vertical = 3.dp), color = if (bright) Color.White else Color(0xFFFFE36B), fontFamily = Body, fontWeight = FontWeight.ExtraBold,
            fontSize = size, lineHeight = size * 1.25f, softWrap = false, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1)
        if (two) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Cell(" ", size = 14.sp)
            Cell(buyWord.text, lit == true, size = 14.sp)
            Cell(sellWord.text, lit == false, size = 14.sp)
        }
        for (rate in rates) Row(Modifier.answerClick(onPreview = { reader.preview(rate.reading) }) { reader.preview(rate.reading) }, Arrangement.spacedBy(6.dp)) {
            Cell(rate.currency.text(rate.per))
            if (rate.buy != null) Cell(moneyText(rate.buy), lit == true)
            Cell(moneyText(rate.sell), lit == false)
        }
    }

internal val buyWord = Reading("קנ|ייה", "kni|jˈa")
internal val sellWord = Reading("מ|כי|רה", "me|χi|ʁˈa")

internal fun currencyRounds(level: Difficulty, random: Random): List<Challenge> {
    val abroad = Currency.entries.drop(1).shuffled(random)
    val shekels = listOf(1, 2, 5, 10, 20, 50, 100, 200)
    if (level != Difficulty.TEEN) {
        val first = (listOf(Currency.SHEKEL, Currency.DOLLAR, Currency.EURO) + abroad.first { it != Currency.DOLLAR && it != Currency.EURO }).shuffled(random)
        val second = (listOf(Currency.DOLLAR, Currency.EURO) + listOf(Currency.SHEKEL, Currency.POUND, Currency.YEN, Currency.FRANC).shuffled(random).take(2)).shuffled(random)
        val dollar = Rate(Currency.DOLLAR, listOf(300, 400).random(random))
        val euro = Rate(Currency.EURO, listOf(400, 500).random(random))
        val price = (4..12).random(random)
        val euros = (3..12).random(random)
        return listOf(
            PostcardRound(first, codes = false, random),
            ExchangeRound(listOf(dollar), payQuestion, itemCosts + Currency.DOLLAR.amount(price), "camera", Currency.DOLLAR.text(price), Currency.SHEKEL, shekels.take(6), dollar.shekels(price), live = true),
            PostcardRound(second, codes = true, random),
            ExchangeRound(listOf(euro), changeQuestion, weHave + moneyReading(euro.shekels(euros) * 100), "suitcase", moneyText(euro.shekels(euros) * 100), Currency.EURO, listOf(1, 2, 5, 10, 20), euros, live = true),
        )
    }
    fun rate(range: IntRange) = range.random(random) * 10
    val dollar = Rate(Currency.DOLLAR, rate(32..38))
    val yen = Rate(Currency.YEN, 250, per = 100)
    val price = listOf(20, 30, 40, 50).random(random)
    val toy = listOf(400, 600, 800, 1000).random(random)
    // The counter sells dear and buys cheap.
    val counter = listOf(Currency.DOLLAR, Currency.EURO).map { currency ->
        val middle = if (currency == Currency.DOLLAR) 36 else 40
        Rate(currency, (middle + 1) * 10, (middle - 1) * 10)
    }
    fun counter(buys: Boolean): ExchangeRound {
        val rate = counter.random(random)
        val amount = listOf(50, 100).random(random)
        val right = rate.shekels(amount, if (buys) rate.sell else rate.buy!!)
        val trap = rate.shekels(amount, if (buys) rate.buy!! else rate.sell)
        return ExchangeRound(counter, if (buys) payerQuestion else takerQuestion, (if (buys) customerBuys else customerSells) + rate.currency.amount(amount), "suitcase", rate.currency.text(amount),
            Currency.SHEKEL, shekels, right, live = false, trap = trap, reason = if (buys) sellRate else buyRate, buyColumn = !buys)
    }
    val drop = random.nextBoolean()
    return listOf(
        PostcardRound(Currency.entries.shuffled(random), codes = true, random),
        if (random.nextBoolean()) ExchangeRound(listOf(dollar), payQuestion, itemCosts + Currency.DOLLAR.amount(price), "camera", Currency.DOLLAR.text(price), Currency.SHEKEL, shekels, dollar.shekels(price), live = false)
        else ExchangeRound(listOf(yen), payQuestion, itemCosts + Currency.YEN.amount(toy), "camera", Currency.YEN.text(toy), Currency.SHEKEL, shekels, yen.shekels(toy), live = false),
        counter(true),
        ShopsRound.deal(random),
        counter(false),
        RateRound(if (drop) 400 else 330, if (drop) listOf(330, 340, 350, 360).random(random) else listOf(370, 380, 390, 400).random(random)),
    )
}
