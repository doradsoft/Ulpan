package com.doradsoft.ulpan.quiz

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong
import kotlinx.coroutines.delay

@Composable
internal fun QuizScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val rows = remember(game) {
        assets.open("quiz_" + game.name.lowercase() + ".tsv").bufferedReader()
            .useLines { lines -> lines.map { it.split('\t') }.toList() }
    }
    ChallengeRounds(game, home, level) { difficulty, random ->
        quizDeal(rows, difficulty, random).map { quiz ->
            val startGlobe = difficulty == Difficulty.TEEN && quiz.point.isNotEmpty() && random.nextBoolean()
            val dotPattern = random.nextInt(4)
            QuizRound(quiz, startGlobe, dotPattern)
        }
    }
}

internal class QuizRound(
    private val quiz: Quiz,
    private val startGlobe: Boolean = false,
    private val dotPattern: Int = 0,
) : Challenge {
    override val question = quiz.question
    override val hint = TimedHint(5800)
    override val varietyKey get() = "${quiz.group}:${quiz.key}:${quiz.text.take(24)}"
    override val source = when (quiz.key) {
        "fill" -> "השלימו את המילים לפי סדר הקריאה"
        "count" -> "שתי הקבוצות יחד שוות לכמות למעלה"
        "read" -> "חזרו אל הקטע וחפשו רמזים"
        "pair", "word" -> "קראו את הזוג מימין לשמאל"
        "next" -> "חפשו המשך שמתאים לכל הפרטים"
        "opposite" -> "מצאו מילה בעלת משמעות הפוכה"
        "synonym" -> "בחרו מילה אחרת שמשמעותה דומה"
        "plural" -> "בדקו אם המילה מקבלת סיומת ־ים, ־ות, ־יים או צורה מיוחדת"
        "mezuzah" -> "זכרו את צד ימין בכניסה, השליש העליון והמנהג המצוין"
        "tzitzit" -> "בדקו את מספר הכנפות, החוטים, הקשרים והמנהג"
        "tefillin" -> "בדקו את המיקום, סדר ההנחה והחליצה והמנהג"
        "after_blessing" -> "בדקו את סוג המאכל, השיעור והזמן"
        "kosher_kitchen" -> "שמרו על הפרדה בין בשרי, חלבי ופרווה"
        "kosher_signs" -> "בדקו את סימני הכשרות והמקור בהלכה"
        "creation" -> "חשבו על סדר ששת ימי הבריאה והשבת"
        "animal_diet" -> "בדקו אם בעל החיים אוכל צמחים, בשר או גם וגם"
        "animal_homes" -> "התאימו לכל בעל חיים את הבית או בית הגידול שלו"
        "recycling" -> "מיינו לפי כללי המיחזור בישראל וכבוד הגניזה"
        "road_safety" -> "זכרו את תמרורי ישראל וכללי חציית הכביש הבטוחה"
        "emergency" -> "תוכן חינוכי לפי הנחיות פיקוד העורף ומוקדי ההצלה"
        "prayer_order" -> "חשבו על סדר היום, מבנה הסידור והברכה המתאימה"
        "shabbat_havdalah" -> "זכרו את סדר שולחן שבת, קידוש והבדלה והמנהג המצוין"
        "shabbat_melachot" -> "בדקו מה מותר, מה אסור ולאיזו מלאכה או דין זה שייך"
        "terumot" -> "זכרו את סדר ההפרשה, שנות השמיטה ופירות ארץ ישראל"
        "hanukkiah" -> "מניחים מימין לשמאל ומדליקים משמאל לימין עם השמש"
        "bein_adam" -> "חשבו על כבוד, חסד, אמת ודרך ארץ לפי התורה"
        "gender_numbers" -> "בדקו את המין הדקדוקי של שם העצם בצורת היחיד"
        "word_roots" -> "חפשו את אותיות השורש החוזרות או תבנית הבניין"
        "phonemes" -> "הקשיבו לצליל שבתחילת המילה או בסופה"
        "weekdays" -> "ספרו לפי סדר ימי השבוע מיום ראשון עד שבת"
        "weather" -> "חשבו על העונות, המדחום ומזג האוויר בישראל"
        "moon_phases" -> "עקבו אחר התמלאות והתמעטות הירח לאורך החודש העברי"
        "shekels" -> "בדקו את ערך המטבעות והשטרות, הפריטה והעודף"
        "shopping" -> "השוו מחיר ליחידה, בדקו מבצעים, תאריך תפוגה וקבלה"
        "currency" -> "בדקו את שם המטבע, קוד התקן, שער התרגול וכיוון ההמרה"
        "digital_clock" -> "שימו לב לשעות משמאל, לדקות מימין ולחלק היום"
        "digital_duration" -> "עקבו אחרי שעת ההתחלה, משך הפעילות ושעת הסיום"
        "analog_duration" -> "זכרו שכל מספר על הלוח הוא חמש דקות וסיבוב מלא הוא שעה"
        "length_measure" -> "יישרו לאפס בסרגל, בדקו את השנתות והשוו יחידות אורך"
        "kitchen_measure" -> "שימו לב ליחידות המידה, איפוס הקערה ויחס המתכון"
        "emotions" -> "שימו לב להבעת הפנים, לגבות, לפה, לשפת הגוף ולסיטואציה"
        "river_crossing" -> "שמרו על מגבלת הסירה, הימנעו מקונפליקטים וחשבו צעד אחד קדימה"
        "tower_of_hanoi" -> "מזיזים טבעת עליונה אחת בכל צעד ולעולם לא מניחים גדולה על קטנה"
        "magic_squares" -> "חשבו את סכום הקסם המשותף לכל שורה, טור ואלכסון"
        "matchsticks" -> "בדקו אילו מקלות זזים בין הספרות וסימן הפעולה או חולקים צלע משותפת"
        "symmetry" -> "דמיינו מראה לאורך הציר ובדקו את המרחק והכיוון ההפוך"
        "rhymes" -> "הקשיבו לצליל שבסוף המילה ומצאו מילה שמסתיימת באותו צליל"
        else -> "הסיכה מסמנת את מיקום עיר הבירה"
    }
    override val minimumHeight = 510.dp
    override val readings = listOfNotNull(quiz.body)
    override val autoReadings = if (quiz.mapArt == null) readings else emptyList()
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)
    override fun onNumber(index: Int): Boolean? {
        val right = quiz.matches(index) ?: return null
        hint.dismiss()
        miss = index.takeUnless { right }
        attempt++
        return right
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val panel = RoundedCornerShape(21.dp)
            Column(Modifier.fillMaxWidth().weight(1.18f).background(Color.White, panel)
                .border(1.dp, Color(0xFFB5D3CF), panel).padding(9.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (quiz.counters.isNotEmpty()) Parts(quiz.counters, solved, hint.visible, dotPattern)
                else {
                    val voice = requireNotNull(quiz.body)
                    val map = quiz.point.isNotEmpty()
                    val artId = quiz.art?.let(::quizArtId)
                    val body = if (solved) quiz.revealed() else quiz.text
                    val current = if (solved) null else reader.highlightFor(voice)
                    if (artId != null) {
                        Image(painterResource(artId), null, Modifier.weight(1.1f).padding(4.dp))
                    }
                    ReadAlongText(readAlong(body, current), Modifier.fillMaxWidth().weight(if (map) .4f else if (artId != null) .75f else 1f)
                        .clickable(enabled = !solved) { reader.read(voice) }.wrapContentHeight(),
                        style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center), maxLines = 8,
                        autoSize = TextAutoSize.StepBased(11.sp, if (body.length < 30) 36.sp else 25.sp))
                    if (map) CapitalMap(quiz, startGlobe, Modifier.weight(1.4f))
                }
            }
            if (hint.visible || solved) {
                BasicText(quiz.clue, Modifier.fillMaxWidth().height(38.dp).wrapContentHeight(), maxLines = 2,
                    style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center), autoSize = TextAutoSize.StepBased(11.sp, 18.sp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quiz.choices.indices.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (index in row) {
                            val value = quiz.choices[index]
                            val right = solved && value == quiz.answer
                            val wrong = miss == index
                            val fill = if (right) Color(0xFFCCF1DF) else if (wrong) Color(0xFFFFD7CD) else Color.White
                            Pressable(Modifier.weight(1f).fillMaxHeight(), fill, if (wrong) Color(0xFFB52F1E) else Teal,
                                enabled = !solved, tag = "quiz-choice-$index",
                                onPreview = if (quiz.counters.isNotEmpty()) ConsumeAnswerHold else ({ reader.preview(value) }),
                                onClick = { onNumber(index)?.let(answer) }) {
                                val content = Modifier.fillMaxSize().padding(start = 22.dp, end = 7.dp, top = 5.dp, bottom = 5.dp)
                                if (quiz.counters.isNotEmpty()) Dots(value.toInt(), Teal, content, pattern = dotPattern)
                                else BasicText(value, content.wrapContentHeight(), maxLines = 4,
                                    style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center), autoSize = TextAutoSize.StepBased(10.sp, 24.sp))
                                Text(if (right) "✓" else if (wrong) "×" else (index + 1).toString(),
                                    Modifier.align(Alignment.TopStart).padding(3.dp).background(Paper, CircleShape).size(19.dp),
                                    fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink,
                                    fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun quizArtId(stem: String): Int = when (stem) {
    "food_bread" -> R.drawable.food_bread
    "food_noodles" -> R.drawable.food_noodles
    "food_juice" -> R.drawable.food_juice
    "food_cucumber" -> R.drawable.food_cucumber
    "food_milk" -> R.drawable.food_milk
    "food_tomato" -> R.drawable.food_tomato
    "food_egg" -> R.drawable.food_egg
    "food_tree" -> R.drawable.food_tree
    "shelf_yogurt" -> R.drawable.shelf_yogurt
    "fruit_banana" -> R.drawable.fruit_banana
    "fruit_pear" -> R.drawable.fruit_pear
    "fruit_strawberry" -> R.drawable.fruit_strawberry
    "color_purple" -> R.drawable.color_purple
    "color_red" -> R.drawable.color_red
    "color_green" -> R.drawable.color_green
    "color_blue" -> R.drawable.color_blue
    "animal_buffalo" -> R.drawable.animal_buffalo
    "animal_cow" -> R.drawable.animal_cow
    "animal_sheep" -> R.drawable.animal_sheep
    "animal_goat" -> R.drawable.animal_goat
    "animal_gazelle" -> R.drawable.animal_gazelle
    "animal_lion" -> R.drawable.animal_lion
    "animal_elephant" -> R.drawable.animal_elephant
    "animal_zebra" -> R.drawable.animal_zebra
    "animal_donkey" -> R.drawable.animal_donkey
    "animal_pig" -> R.drawable.animal_pig
    "animal_camel" -> R.drawable.animal_camel
    "animal_rabbit" -> R.drawable.animal_rabbit
    "animal_deer" -> R.drawable.animal_deer
    "animal_ibex" -> R.drawable.animal_ibex
    else -> error("Unknown quiz art: $stem")
}

@Composable
internal fun RegionMap(stem: String, description: String, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val image = remember(stem) {
        assets.open("world/$stem.webp").use { checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap() }
    }
    Image(image, description, modifier)
}

@Composable
private fun CapitalMap(quiz: Quiz, startGlobe: Boolean, modifier: Modifier) {
    var globe by remember(quiz, startGlobe) { mutableStateOf(startGlobe) }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val panel = Modifier.weight(1f).fillMaxWidth().wrapContentSize().aspectRatio(2.5f)
        if (globe) Box(panel.testTag("world-view")) {
            Image(painterResource(R.drawable.world_land), "מפת העולם", Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width * (quiz.point[0] + 180) / 360, size.height * (86 - quiz.point[1]) / 144)
                drawCircle(Color.White, 8.dp.toPx(), center)
                drawCircle(Color(0xFFC63420), 6.dp.toPx(), center)
                drawCircle(Color.White, 2.dp.toPx(), center)
            }
        } else RegionMap(requireNotNull(quiz.mapArt), "המדינה מסומנת בעיגול", panel.testTag("country-view"))
        Text(if (globe) "לתקריב המדינה" else "למפת העולם",
            Modifier.testTag("switch-map").padding(top = 3.dp).background(Paper, CircleShape)
                .clickable { globe = !globe }.padding(horizontal = 18.dp, vertical = 6.dp),
            fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal, fontSize = 16.sp)
    }
}

@Composable
private fun Parts(values: List<Int>, solved: Boolean, hint: Boolean, pattern: Int) {
    val (total, known, missing) = values
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Dots(total, Teal, Modifier.fillMaxWidth().weight(1f), if (hint) known else total, pattern)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            repeat(2) { index ->
                val tile = Modifier.weight(1f).fillMaxHeight().background(
                    if (index == missing) Color(0xFFFFEDC1) else Paper, RoundedCornerShape(12.dp))
                if (index == missing && !solved) Box(tile, contentAlignment = Alignment.Center) {
                    Text("?", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                } else Dots(if (index == missing) total - known else known,
                    if (index == missing) Orange else Teal, tile.padding(6.dp), pattern = pattern)
                if (index == 0) Text(" + ", fontSize = 24.sp, color = Teal)
            }
        }
    }
}

private val Orange = Color(0xFFDA6926)

private fun dotCoordinates(count: Int, pattern: Int): List<Pair<Float, Float>> {
    if (pattern == 1 && count in 1..6) {
        return when (count) {
            1 -> listOf(0f to 0f)
            2 -> listOf(-.6f to -.45f, .6f to .45f)
            3 -> listOf(-.75f to -.55f, 0f to 0f, .75f to .55f)
            4 -> listOf(-.55f to -.55f, .55f to -.55f, -.55f to .55f, .55f to .55f)
            5 -> listOf(-.65f to -.65f, .65f to -.65f, 0f to 0f, -.65f to .65f, .65f to .65f)
            else -> listOf(-.65f to -.65f, 0f to -.65f, .65f to -.65f, -.65f to .65f, 0f to .65f, .65f to .65f)
        }
    }
    val columns = when (pattern) {
        1 -> minOf(3, count)
        2 -> minOf(5, count)
        3 -> if (count <= 3) count else minOf(4, (count + 1) / 2)
        else -> minOf(4, count)
    }
    val rows = (count + columns - 1) / columns
    return List(count) { i ->
        val row = i / columns
        val rowCount = if (row == rows - 1) count - row * columns else columns
        val offset = if (pattern == 3) (rowCount - 1) / 2f else (columns - 1) / 2f
        (i % columns - offset) to (row - (rows - 1) / 2f)
    }
}

@Composable
private fun Dots(count: Int, color: Color, modifier: Modifier, boundary: Int = count, pattern: Int = 0) {
    Canvas(modifier.semantics { contentDescription = count.toString() }) {
        val coords = dotCoordinates(count, pattern)
        val spanX = (coords.maxOf { it.first } - coords.minOf { it.first }) + 1f
        val spanY = (coords.maxOf { it.second } - coords.minOf { it.second }) + 1f
        val step = minOf(size.width / spanX, size.height / spanY, 46.dp.toPx())
        coords.forEachIndexed { i, (gx, gy) ->
            val x = center.x + gx * step
            val y = center.y + gy * step
            drawCircle(if (i < boundary) color else Orange, step * .39f, Offset(x, y))
            drawCircle(Color.White.copy(alpha = .45f), step * .10f, Offset(x - step * .12f, y - step * .13f))
        }
    }
}
