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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.random.Random

private val dayNames = listOf(Reading("רא|שון", "ʁi|ʃˈon"), Reading("ש|ני", "ʃe|nˈi"), Reading("שלי|שי", "ʃli|ʃˈi"), Reading("ר|בי|עי", "ʁe|vi|ʔˈi"), Reading("ח|מי|שי", "χa|mi|ʃˈi"))
private val until = Reading("טוב עד", "tˈov ʔˈad")
private val mealQuestion = Reading("מה אוכ|לים כל יום?", "mˈa ʔoχ|lˈim kˈol jˈom")
private val spoiled = Reading("זה כבר ית|קל|קל", "zˈe kvˈaʁ jit|kal|kˈel")
private val eatFirst = Reading("מ|ש|הו א|חר ית|קל|קל קו|דם", "mˈa|ʃe|hu ʔa|χˈeʁ jit|kal|kˈel kˈo|dem")
private val nothingWasted = Reading("ש|מר|נו על ה|או|כל!", "ʃa|mˈaʁ|nu ʔˈal ha|ʔˈo|χel")

/** Something to eat, and the last day on which it is good. */
internal class Food(val product: Product, val last: Int) {
    val reading: Reading get() = product.reading + until + dayNames[last]
}

/**
 * The refrigerator before the week. Every day gets one thing, and nothing may spoil. A choice after which the week cannot be finished is a
 * miss at once. With more food than days, the round ends when every day is full, and what is left should not have been bought.
 */
internal class MealRound(val foods: List<Food>, val days: Int) : Challenge {
    override val question = mealQuestion
    override val source = if (foods.size > days) "יש יותר אוכל מימים: מה שנשאר היה עדיף לא לקנות" else "קודם אוכלים את מה שמתקלקל ראשון"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = foods.map { it.reading } + dayNames.take(days) + listOf(spoiled, eatFirst)
    override val completionReading get() = nothingWasted
    override val missReading get() = missed
    override val varietyKey get() = foods.joinToString { "${it.product}${it.last}" }
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = plan.count { it != null }

    /** The food of every day. */
    internal var plan by mutableStateOf(List<Food?>(days) { null })
        private set
    internal var picked by mutableStateOf<Food?>(null)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var wrong by mutableStateOf<Food?>(null)
    private var attempt by mutableIntStateOf(0)

    val waiting get() = foods.filter { it !in plan }

    private fun possible(plan: List<Food?>): Boolean {
        val rest = foods.filter { it !in plan }.sortedBy { it.last }.toMutableList()
        for (day in plan.indices) if (plan[day] == null) rest.remove(rest.firstOrNull { it.last >= day } ?: return false)
        return true
    }

    internal fun pick(food: Food) {
        hint.dismiss()
        picked = if (picked == food) null else food
    }

    internal fun put(food: Food, day: Int): Boolean? {
        if (plan[day] != null || food in plan) return null
        hint.dismiss()
        picked = null
        val next = plan.mapIndexed { i, old -> if (i == day) food else old }
        missed = if (food.last < day) spoiled else if (!possible(next)) eatFirst else null
        if (missed != null) {
            wrong = food
            attempt++
            return false
        }
        plan = next
        return if (null in plan) null else true
    }

    /** The first free day and the food that spoils first. */
    internal val step: Pair<Food, Int>? get() {
        val day = plan.indexOf(null).takeIf { it >= 0 } ?: return null
        return waiting.filter { it.last >= day }.minByOrNull { it.last }?.let { it to day }
    }

    override fun onNumber(index: Int): Boolean? = null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(foods.map { it.product.picture })
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun give(food: Food, day: Int) {
            if (!solved) put(food, day)?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().weight(0.8f), Arrangement.spacedBy(6.dp)) {
                for (day in 0 until days) {
                    val food = plan[day]
                    val lit = over == day || hint.visible && step?.second == day || picked != null && food == null
                    val name = dayNames[day]
                    Column(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[day] = it.boundsInRoot() }.clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .border(if (lit) 4.dp else 2.dp, if (lit) Color(0xFFE79D13) else if (food != null) Color(0xFF3FA35B) else Color(0xFFB8D4E3), RoundedCornerShape(16.dp))
                        .answerClick(onPreview = { reader.preview(name) }) { picked?.let { give(it, day) } ?: reader.preview(name) }
                        .testTag("day-$day").semantics { contentDescription = name.text }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(name.text, Modifier.fillMaxWidth().background(Color(0xFF2F78C8)).padding(vertical = 4.dp), color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold,
                            fontSize = 17.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, maxLines = 1)
                        Box(Modifier.weight(1f).fillMaxWidth().padding(4.dp), Alignment.Center) {
                            if (food != null) Image(pictures.getValue(food.product.picture), null, Modifier.fillMaxSize().sizeIn(maxWidth = 120.dp, maxHeight = 120.dp))
                        }
                    }
                }
            }
            // The refrigerator with two glass shelves.
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1.3f).zIndex(1f).background(Color(0xFFDCEEF7), RoundedCornerShape(22.dp)).border(6.dp, Color(0xFFAEBAC6), RoundedCornerShape(22.dp))
                .padding(14.dp).testTag("fridge"), Alignment.Center) {
                val columns = if (maxWidth > 620.dp) foods.size else (foods.size + 1) / 2
                val rows = foods.chunked(columns)
                val side = minOf((maxWidth - 10.dp * (columns - 1)) / columns, 170.dp)
                val tall = minOf((maxHeight - 12.dp * (rows.size - 1)) / rows.size, side * 1.35f)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    for (row in rows) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (food in row) Box(Modifier.size(side, tall)) {
                            if (food !in plan) key(food) {
                                DragCard("food-${foods.indexOf(food)}", food.reading, picked == food || hint.visible && step?.first == food, if (wrong == food) shake.value else 0f, places, reader,
                                    { over = it }, { give(food, it) }, { if (!solved) { pick(food); reader.preview(food.reading) } }, Modifier.fillMaxSize()) {
                                    Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(pictures.getValue(food.product.picture), null, Modifier.weight(1f))
                                        Text("${until.text}\n${dayNames[food.last].text}", Modifier.fillMaxWidth().background(Color(0xFFFFE36B), RoundedCornerShape(8.dp)), color = Ink, fontFamily = Body,
                                            fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        private val fresh = listOf(Product.YOGURT, Product.MILK, Product.BREAD, Product.STRAWBERRY, Product.GRAPES, Product.APPLE)

        /** One thing for every day and [extra] more, which spoils before anybody can eat it. */
        fun deal(days: Int, extra: Int, random: Random): MealRound {
            val products = fresh.shuffled(random)
            while (true) {
                val lasts = List(days) { (it until days).random(random) }
                // At least one day has to be saved for something that spoils soon.
                if (lasts.count { it < days - 1 } < 2 || lasts.sorted() == lasts && lasts.toSet().size == days) continue
                val more = List(extra) { (0 until days - 2).random(random) }
                return MealRound((lasts + more).zip(products) { last, product -> Food(product, last) }.shuffled(random), days)
            }
        }
    }
}
