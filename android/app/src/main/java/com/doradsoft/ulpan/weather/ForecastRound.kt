package com.doradsoft.ulpan.weather

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.random.Random

/** The forecast of one day: degrees, the chance of rain or snow in percent, and wind in kilometers an hour. */
internal data class Forecast(val min: Int, val max: Int, val rain: Int, val wind: Int)

/** Something to do outside, that needs its own weather. Keep in sync with SwiftUI. */
internal enum class Plan(val reading: Reading, val picture: String, val sky: String, val fits: (Forecast) -> Boolean) {
    KITE(Reading("ל|ה|עיף ע|פי|פון", "le|ha|ʔˈif ʔa|fi|fˈon"), "kite", "wind", { it.wind >= 30 && it.rain < 30 }),
    SNOWMAN(Reading("לב|נות איש ש|לג", "liv|nˈot ʔˈiʃ ʃˈe|leɡ"), "snowman", "snow_cloud", { it.max <= 2 && it.rain >= 50 }),
    PUDDLES(Reading("לק|פוץ בשלו|ליות", "lik|pˈots biʃlu|lijˈot"), "item_boots", "rain_cloud", { it.max > 2 && it.rain >= 50 }),
    BEACH(Reading("לנ|סו|ע ל|ים", "lin|sˈo|a la|jˈam"), "beach", "sun", { it.max >= 30 && it.wind < 30 }),
    PICNIC(Reading("ל|ע|רוך פיק|ניק", "la|ʔa|ʁˈoχ pˈik|nik"), "basket", "cloud", { it.max in 15..29 && it.rain < 30 && it.wind < 30 }),
}

private val planQuestion = Reading("מ|תי כ|דאי?", "ma|tˈaj ke|dˈaj")
internal val dayNames = listOf(Reading("יום א׳", "jˈom ʁiʃˈon"), Reading("יום ב׳", "jˈom ʃenˈi"), Reading("יום ג׳", "jˈom ʃliʃˈi"),
    Reading("יום ד׳", "jˈom ʁeviʔˈi"), Reading("יום ה׳", "jˈom χamiʃˈi"))

internal fun forecast(count: Int, numbers: Boolean, random: Random): ForecastRound {
    fun pick(range: IntRange) = range.random(random)
    val plans = Plan.entries.shuffled(random).take(count)
    val days = plans.map { plan ->
        when (plan) {
            Plan.KITE -> Forecast(pick(10..13), pick(18..24), pick(0..2) * 5, pick(7..9) * 5)
            Plan.SNOWMAN -> Forecast(-pick(3..6), pick(-1..1), pick(16..19) * 5, pick(1..3) * 5)
            Plan.PUDDLES -> Forecast(pick(5..8), pick(10..13), pick(16..19) * 5, pick(2..4) * 5)
            Plan.BEACH -> Forecast(pick(22..25), pick(31..35), 0, pick(1..2) * 5)
            Plan.PICNIC -> Forecast(pick(12..15), pick(21..25), pick(0..1) * 5, pick(1..2) * 5)
        }
    }
    return ForecastRound(plans, days, plans.shuffled(random), numbers)
}

/** The player reads the forecast of the week and puts every plan on the day that suits it. [plans] belong to the [days] in the same order. */
internal class ForecastRound(val plans: List<Plan>, val days: List<Forecast>, val tray: List<Plan>, private val numbers: Boolean) : Challenge {
    override val question = planQuestion
    override val source = if (numbers) "עפיפון: רוח חזקה בלי גשם · פיקניק: יום נעים ויבש · איש שלג: שלג וקרוב לאפס" else "התאימו לכל יום את מה שכדאי לעשות בו"
    override val readings get() = tray.map { it.reading } + dayNames.take(days.size)
    override val completionReading get() = last?.reading
    override val missReading get() = missed?.reading
    override val varietyKey get() = "$plans:$numbers"
    override val hint = TimedHint(5000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptySet<Plan>())
        private set
    private var picked by mutableStateOf<Plan?>(null)
    private var last by mutableStateOf<Plan?>(null)
    private var missed by mutableStateOf<Plan?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Returns false when the weather of [day] does not suit the plan, and true when the whole week is planned. */
    internal fun put(plan: Plan, day: Int): Boolean? {
        if (plan in placed || plans[day] in placed) return null
        hint.dismiss()
        picked = null
        if (!plan.fits(days[day])) {
            missed = plan
            attempt++
            return false
        }
        missed = null
        last = plan
        placed = placed + plan
        return if (placed.size == plans.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        picked = tray.getOrNull(index)?.takeIf { it !in placed } ?: picked
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(plans.map { it.picture } + plans.map { it.sky } + listOf("umbrella", "wind"))
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val hinted = if (hint.visible) picked ?: tray.firstOrNull { it !in placed } else null
        fun give(plan: Plan, day: Int) {
            val before = placed.size
            val result = put(plan, day)
            if (result == null && placed.size > before) reader.preview(plan.reading)
            result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            for (day in days.indices) {
                val full = solved || plans[day] in placed
                val shape = RoundedCornerShape(18.dp)
                val lit = !full && (over == day || hinted == plans[day] || picked != null)
                Row(Modifier.fillMaxWidth().widthIn(max = 720.dp).weight(1f).background(Color(if (full) 0xFFDDF0DA else 0xFFE9F4FA), shape)
                    .border(if (lit) 4.dp else 2.dp, Color(if (lit) 0xFFE79D13 else if (full) 0xFF7DB874 else 0xFFB8D4E3), shape)
                    .onGloballyPositioned { places[day] = it.boundsInRoot() }
                    .answerClick(enabled = !solved, onPreview = { reader.preview(dayNames[day]) }) { picked?.let { give(it, day) } ?: reader.preview(dayNames[day]) }
                    .padding(horizontal = 12.dp).testTag("day-$day").semantics { contentDescription = describe(day) },
                    Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(dayNames[day].text, Modifier.weight(0.9f), color = Ink, fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, maxLines = 1)
                    if (!numbers) Image(pictures.getValue(plans[day].sky), null, Modifier.size(64.dp))
                    Column(Modifier.weight(0.7f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Figure("${days[day].max}°", Color(0xFFC63D2F), if (numbers) 24 else 34)
                        if (numbers) Figure("${days[day].min}°", Color(0xFF2F69A8), 18)
                    }
                    if (numbers) {
                        Measure("${days[day].rain}%", pictures.getValue("umbrella"), Modifier.weight(0.8f))
                        Measure("${days[day].wind}", pictures.getValue("wind"), Modifier.weight(0.8f), "קמ״ש")
                    }
                    Box(Modifier.size(56.dp).background(Color.White, CircleShape).border(2.dp, Color(if (lit) 0xFFE79D13 else 0xFFB8D4E3), CircleShape), Alignment.Center) {
                        if (full) Image(pictures.getValue(plans[day].picture), null, Modifier.size(42.dp))
                        else Text("?", color = Color(0xFF5C6675), fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 32.sp)
                    }
                }
            }
            if (!solved) {
                val shake = rememberShake(attempt)
                Row(Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp)).padding(8.dp),
                    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    for (plan in tray) {
                        val size = Modifier.weight(1f, fill = false).widthIn(max = 92.dp).aspectRatio(1f)
                        if (plan in placed) Spacer(size) else DragCard("plan-$plan", plan.reading, plan == picked || plan == hinted, if (plan == missed) shake.value else 0f, places, reader,
                            { over = it }, { give(plan, it) }, { picked = plan; reader.preview(plan.reading) }, size) {
                            Image(pictures.getValue(plan.picture), null, Modifier.fillMaxSize(0.8f))
                        }
                    }
                }
            }
        }
    }

    private fun describe(day: Int) = with(days[day]) { "${dayNames[day].text}, $min עד $max מעלות, סיכוי לגשם $rain אחוז, רוח $wind קמ״ש" }

    @Composable
    private fun Figure(text: String, color: Color, size: Int) = Text(text, color = color, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = size.sp,
        lineHeight = (size + 4).sp, maxLines = 1, style = TextStyle(textDirection = TextDirection.Ltr))

    @Composable
    private fun Measure(text: String, picture: ImageBitmap, modifier: Modifier, unit: String? = null) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Image(picture, null, Modifier.size(20.dp))
        Figure(text, Ink, 17)
        if (unit != null) Text(unit, color = Color(0xFF5C6675), fontFamily = Body, fontSize = 11.sp, lineHeight = 12.sp)
    }
}
