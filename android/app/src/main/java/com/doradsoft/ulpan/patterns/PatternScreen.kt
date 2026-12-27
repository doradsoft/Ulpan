package com.doradsoft.ulpan.patterns

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

@Composable
internal fun PatternScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val deck = remember(game, level) {
        assets.open("pattern_" + game.name.lowercase() + ".txt").bufferedReader()
            .useLines { PatternDeck(it, level) }
    }
    ChallengeRounds(game, home, level) { _, random ->
        deck.deal(random).map { PatternRound(game, it) }
    }
}

internal class PatternRound(private val game: Game, private val puzzle: PatternPuzzle) : Challenge {
    override val question = when (game) {
        Game.ODD_ONE -> Reading("מה יו|צא דו|פן?", "mˈa jo|tsˈe dˈo|fen")
        Game.MOTION_PATTERNS -> Reading("מה ה|צו|רה ה|ב|אה?", "mˈa ha|tsu|ʁˈa ha|ba|ʔˈa")
        Game.VISUAL_MATRIX -> Reading("מה ח|סר ב|לו|ח?", "mˈa χa|sˈeʁ ba|lˈu|aχ")
        Game.SHAPE_ANALOGY -> Reading("אי|זו צו|רה מש|לי|מה את ה|ק|שר?", "ʔˈej|zo tsu|ʁˈa maʃ|li|mˈa ʔˈet ha|kˈe|ʃeʁ")
        Game.PATTERN_PATCH -> Reading("מה ה|ח|לק ה|ח|סר?", "mˈa ha|χˈe|lek ha|χa|sˈeʁ")
        Game.PAPER_FOLDING -> Reading("הי|כן י|היו ה|חו|רים?", "hej|χˈan ji|hjˈu ha|χo|ʁˈim")
        else -> error("Unknown visual reasoning lesson $game")
    }
    private val continuous = game == Game.PATTERN_PATCH
    override val source = if (continuous || puzzle.odd) "בחרו אחת מהאפשרויות"
        else "קראו כל שורה מימין לשמאל"
    override val varietyKey get() = "${puzzle.family}:${puzzle.answer}:${puzzle.hole}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 480.dp
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    override fun onNumber(index: Int): Boolean? {
        val right = puzzle.matches(index) ?: return null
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
        // Sheets hold up to 8x8 tiles. Decode only the pages used in the current stage.
        val assets = LocalContext.current.assets
        val pages = remember(puzzle, game) {
            (puzzle.cells + puzzle.choices).map { it / 64 }.distinct().associateWith { page ->
                val file = "pattern_" + game.name.lowercase() + "_$page.webp"
                assets.open(file).use { checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap() }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val count = puzzle.choices.size
            val pairRows = puzzle.odd || (puzzle.rows == 1 && count == 4 && maxWidth < 540.dp && maxHeight >= 340.dp)
            val across = if (pairRows) 2 else count
            val choiceWidth = minOf(202.dp, (maxWidth - 8.dp * (across - 1)) / across)
            val area = maxHeight - 58.dp
            val choiceHeight = minOf(choiceWidth + 18.dp, when {
                puzzle.odd -> area / 2
                pairRows -> area / 3
                else -> area / (puzzle.rows + 1) + 12.dp
            })
            val gap = if (continuous) 0.dp else 4.dp
            // Keep the same absolute drawing scale in the size sequence and in its answers.
            val limit = if (puzzle.family == "size") minOf(choiceWidth - 6.dp, choiceHeight - 20.dp) else 175.dp
            val side = if (puzzle.odd) 0.dp else minOf(limit,
                (maxWidth - gap * (puzzle.columns - 1)) / puzzle.columns,
                (area - choiceHeight * (if (pairRows) 2 else 1) - gap * (puzzle.rows - 1)) / puzzle.rows)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!puzzle.odd) Grid(solved, pages, side, gap)
                BasicText(if (hint.visible || solved) puzzle.clue else puzzle.source,
                    Modifier.fillMaxWidth().height(44.dp).wrapContentHeight(), maxLines = 2,
                    autoSize = TextAutoSize.StepBased(10.sp, 19.sp),
                    style = TextStyle(color = Teal, fontFamily = Body,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(count / across) { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(across) { c ->
                                val index = r * across + c
                                val cap = if (puzzle.family == "size") side - 4.dp else choiceWidth
                                Choice(index, solved, pages, cap, Modifier.size(choiceWidth, choiceHeight), answer)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Grid(solved: Boolean, pages: Map<Int, ImageBitmap>, side: Dp, gap: Dp) {
        val direction = if (continuous) LayoutDirection.Ltr else LayoutDirection.Rtl
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                repeat(puzzle.rows) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(puzzle.columns) { c ->
                            val index = r * puzzle.columns + c
                            val blank = index == puzzle.hole && !solved
                            val shape = RoundedCornerShape(if (continuous) 0.dp else 8.dp)
                            val edge = if (index == puzzle.hole) Teal else Color(0xFFAAC9C3)
                            val frame = if (continuous && !blank) Modifier else Modifier.border(1.dp, edge, shape)
                            Box(Modifier.size(side).background(if (blank) Color(0xFFFFEDC1) else Color.White, shape)
                                .then(frame).testTag("pattern-cell-$index"), contentAlignment = Alignment.Center) {
                                if (blank) Text("?", fontFamily = Body, fontSize = 28.sp, color = Teal, fontWeight = FontWeight.Bold)
                                else Tile(puzzle.cells[index], pages, Modifier.fillMaxSize()
                                    .padding(if (continuous) 0.dp else 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Choice(index: Int, solved: Boolean, pages: Map<Int, ImageBitmap>, cap: Dp,
                       modifier: Modifier, answer: (Boolean) -> Unit) {
        val right = solved && puzzle.matches(index) == true
        val fill = when {
            right -> Color(0xFFCCF1DF)
            miss == index -> Color(0xFFFFD7CD)
            else -> Color.White
        }
        Pressable(modifier, fill, if (miss == index) Color(0xFFB52F1E) else Teal,
            enabled = !solved, tag = "pattern-choice-$index",
            onPreview = ConsumeAnswerHold, onClick = { onNumber(index)?.let(answer) }) {
            Tile(puzzle.choices[index], pages, Modifier.align(Alignment.Center)
                .padding(start = 5.dp, top = 19.dp, end = 5.dp, bottom = 5.dp)
                .sizeIn(maxWidth = cap, maxHeight = cap).fillMaxSize())
            Text(if (right) "✓" else if (miss == index) "×" else (index + 1).toString(),
                Modifier.align(Alignment.TopStart).padding(2.dp).background(Paper, CircleShape).size(18.dp),
                fontSize = 14.sp, lineHeight = 17.sp, color = Ink, fontFamily = Body,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Tile(id: Int, pages: Map<Int, ImageBitmap>, modifier: Modifier) {
    Canvas(modifier) {
        val sheet = pages.getValue(id / 64)
        val unit = sheet.width / 8
        val edge = size.minDimension.toInt()
        drawImage(sheet, srcOffset = IntOffset(id % 8 * unit, id % 64 / 8 * unit),
            srcSize = IntSize(unit, unit),
            dstOffset = IntOffset((size.width.toInt() - edge) / 2, (size.height.toInt() - edge) / 2),
            dstSize = IntSize(edge, edge))
    }
}
