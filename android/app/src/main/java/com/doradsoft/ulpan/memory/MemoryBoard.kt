package com.doradsoft.ulpan.memory

import android.content.res.Resources
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.multiplayer.Player
import com.doradsoft.ulpan.pictures.IllustrationCaption
import com.doradsoft.ulpan.pictures.PictureScene
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random
import kotlinx.coroutines.delay

// The roster survives board changes. The cards and pending reveals belong to one board.
internal class LocalPlayers(val totals: MutableState<List<Player>>, val select: (Int) -> Unit)

@Composable
internal fun MemoryScreen(onHome: () -> Unit, difficulty: Difficulty, today: HebrewDay) {
    val totals = rememberSaveable { mutableStateOf(listOf(Player(1))) }
    key(difficulty, totals.value.size) {
        ChallengeRounds(Game.MEMORY, onHome, difficulty) { age, random ->
            memoryRounds(age, random, today, LocalPlayers(totals) { count ->
                totals.value = List(count) { totals.value.getOrNull(it) ?: Player(it + 1) }
            })
        }
    }
}

internal fun memoryRounds(level: Difficulty, random: Random, today: HebrewDay, players: LocalPlayers? = null): List<MemoryRound> {
    val games = dealMemoryGames(level, random, today)
    return games.mapIndexed { index, game -> MemoryRound(game, players, index, index == games.lastIndex) }
}

internal class MemoryRound(
    val game: MemoryGame,
    private val players: LocalPlayers? = null,
    private val index: Int = 0,
    private val last: Boolean = false,
) : Challenge {
    private val count = players?.totals?.value?.size ?: 1
    override val question = Reading("מצ|או זו|גות של תמו|נות", "mits|ʔˈu zu|ɡˈot ʃel tmu|nˈot")
    override val readings = game.deck.distinct().map { game.subjectOf(it).name }
    override val varietyKey get() = game.deck.distinct().joinToString(",") {
        "${it.name}:${game.subjectOf(it).name.text}"
    }
    override var completionReading: Reading? = null
        private set
    override val source = if (count == 1) "הפכו שני קלפים בכל תור" else "מצאתם זוג? קיבלתם תור נוסף"
    override val boardWidth = 1140.dp
    override val minimumHeight = (if (count == 1) 420.dp else 470.dp) +
        (if (game.pairCount == 10) 100.dp else 0.dp)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var match by rememberSaveable {
            val scores = players?.totals?.value ?: listOf(Player(1))
            mutableStateOf(game.start(scores, index))
        }
        val state = match.cards
        val turn = match.turns.turn
        var enlarged by rememberSaveable { mutableStateOf<PictureScene?>(null) }
        LaunchedEffect(turn) {
            if (state.second != null) {
                delay(1250)
                match = game.reduce(match, MemoryMove.Conceal(turn))
            }
        }
        enlarged?.let { scene -> PaintingDialog(scene) { enlarged = null } }

        val resources = LocalContext.current.resources
        val pictures = remember(game, resources) {
            game.deck.distinct().associateWith { it.memoryPicture(resources, game.subjectOf(it)) }
        }

        fun flip(index: Int) {
            if (state.second != null) return
            if (index in state.matched) {
                enlarged = game.deck[index]
                return
            }
            val next = game.reduce(match, MemoryMove.Flip(turn, index))
            if (match === next || solved) return
            match = next
            val name = game.subjectOf(game.deck[index]).name
            if (next.cards.matched.size == game.deck.size) {
                players?.totals?.value = next.turns.players
                // Submit the last name and applause together so neither cancels the other.
                completionReading = name
                answer(true)
            } else reader.read(name)
        }

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (count > 1) Scoreboard(match.turns, solved) { id, name ->
                match = match.copy(turns = match.turns.rename(id, name))
                players?.totals?.value = match.turns.players
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val wide = maxWidth > maxHeight * 1.2f
                val columns = when (game.pairCount) {
                    2 -> 2
                    4 -> if (wide) 4 else 2
                    6 -> if (wide) 4 else 3
                    else -> if (wide) 5 else 4
                }
                val rows = game.deck.size / columns
                val gap = if (maxWidth < 450.dp || maxHeight < 370.dp) 6.dp else 10.dp
                // Keep tiles recognisable in a narrow portrait grid and a wide PC window.
                val width = (maxWidth - gap * (columns - 1)) / columns
                val height = (maxHeight - gap * (rows - 1)) / rows
                val cardWidth = minOf(width, height * 1.75f)
                val cardHeight = minOf(height, width * 1.12f)
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(rows) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            repeat(columns) { col ->
                                val index = row * columns + col
                                val scene = game.deck[index]
                                val subject = game.subjectOf(scene)
                                MemoryCard(index, subject.name.text, pictures.getValue(scene), state,
                                    cardWidth > cardHeight * 1.35f, cardHeight >= 85.dp,
                                    Modifier.size(cardWidth, cardHeight),
                                    preview = { reader.read(subject.name) }) { flip(index) }
                            }
                        }
                    }
                }
            }
            MemoryProgress(match, game.pairCount, solved, last, players?.select)
        }
    }
}

// Decode only the named part of each painting once per pair, in physical pixels.
@Suppress("DEPRECATION") // The two-argument overload is also available below API 31.
private fun PictureScene.memoryPicture(resources: Resources, subject: MemorySubject = memorySubject): ImageBitmap {
    return resources.openRawResource(background).use { stream ->
        val decoder = checkNotNull(BitmapRegionDecoder.newInstance(stream, false))
        try {
            val bounds = Rect(subject.left * decoder.width / width, subject.top * decoder.height / height,
                subject.right * decoder.width / width, subject.bottom * decoder.height / height)
            checkNotNull(decoder.decodeRegion(bounds, null)).asImageBitmap()
        } finally {
            decoder.recycle()
        }
    }
}

@Composable
private fun MemoryCard(
    index: Int, name: String, picture: ImageBitmap, state: MemoryState, wide: Boolean, large: Boolean,
    modifier: Modifier, preview: () -> Unit, turn: () -> Unit,
) {
    val visible = state.revealed(index)
    val matched = index in state.matched
    val enabled = state.second == null && (matched || !visible)
    val rotation by animateFloatAsState(if (visible) 180f else 0f, tween(260), label = "card turn")
    val shape = RoundedCornerShape(12.dp)
    Box(modifier.testTag("memory-card-$index").clip(shape)
        .answerClick(enabled = enabled, onPreview = if (visible) preview else ConsumeAnswerHold,
            onClickLabel = if (matched) "הגדלת האיור" else "הפיכת קלף", onClick = turn)
        .semantics {
            contentDescription = if (visible) name else "קלף ${index + 1}"
            stateDescription = when {
                matched -> "נמצא זוג"
                visible -> "גלוי"
                else -> "הפוך"
            }
        }) {
        val front = rotation >= 90f
        Box(Modifier.fillMaxSize().graphicsLayer {
            rotationY = if (front) rotation - 180f else rotation
            cameraDistance = 12f * density
        }.clip(shape).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            if (front) {
                val face = Modifier.fillMaxSize().background(Color.White).padding(4.dp)
                if (wide) {
                    Row(face, verticalAlignment = Alignment.CenterVertically) {
                        Image(picture, null, Modifier.weight(1.3f).fillMaxHeight(), contentScale = ContentScale.Fit)
                        MemoryName(name, Modifier.weight(1f).padding(horizontal = 2.dp))
                    }
                } else {
                    Column(face, horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(picture, null, Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Fit)
                        MemoryName(name, Modifier.fillMaxWidth().height(if (large) 23.dp else 17.dp))
                    }
                }
                Box(Modifier.fillMaxSize().border(3.dp, if (matched) Teal else Color(0xFFE5A52D), shape))
                if (matched && large) Box(Modifier.align(Alignment.TopStart).padding(4.dp).size(19.dp)
                    .background(Teal, CircleShape).border(1.dp, Paper, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            } else CardBack()
        }
    }
}

@Composable
private fun MemoryName(name: String, modifier: Modifier) {
    BasicText(name, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(9.sp, 18.sp, 0.5.sp),
        style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}

@Composable
private fun CardBack() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF208273), Ink)))
        val u = size.minDimension
        val tile = u * .22f
        val pattern = Color.White.copy(alpha = .085f)
        var x = -size.height
        while (x < size.width) {
            drawLine(pattern, Offset(x, 0f), Offset(x + size.height, size.height), 1.dp.toPx())
            drawLine(pattern, Offset(x, size.height), Offset(x + size.height, 0f), 1.dp.toPx())
            x += tile
        }
        val rim = 4.dp.toPx()
        drawRoundRect(Color(0xFFE5C278), Offset(rim, rim),
            androidx.compose.ui.geometry.Size(size.width - 2 * rim, size.height - 2 * rim),
            androidx.compose.ui.geometry.CornerRadius(9.dp.toPx()), style = Stroke(1.2.dp.toPx()))
        drawCircle(Color(0xFFFBD684), u * .315f)
        drawCircle(Paper, u * .288f)
    }
    Image(painterResource(R.drawable.ulpan), null, Modifier.fillMaxSize(.48f))
}

@Composable
private fun PaintingDialog(scene: PictureScene, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(12.dp).widthIn(max = 1040.dp).fillMaxWidth()
            .background(Paper, RoundedCornerShape(20.dp)).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(scene.background), scene.description,
                Modifier.weight(1f, fill = false).aspectRatio(scene.aspect)
                    .clip(RoundedCornerShape(12.dp)).testTag("memory-enlarged"))
            Box(Modifier.fillMaxWidth().height(86.dp)) { IllustrationCaption(scene) }
            TextButton(onClick = close) {
                Text("סגירה", fontWeight = FontWeight.Bold, color = Teal, fontFamily = Body, fontSize = 18.sp)
            }
        }
    }
}
