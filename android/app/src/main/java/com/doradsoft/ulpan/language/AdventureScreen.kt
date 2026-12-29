package com.doradsoft.ulpan.language

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.*
import kotlinx.coroutines.delay

private fun AdventureBoard.previews(pack: AdventurePack): List<String> = when (this) {
    is RoomBoard -> choices.map { pack.words.getValue(it).text } + places.map { it.spoken } +
        instructions.map { it.text }
    is StoryBoard -> story.scenes.values.map { it.text }
    is ShopBoard -> choices.map { pack.words.getValue(it).text } + requests.flatMap { listOf(it.which, it.howMany) } +
        listOf("Which item?", "How many?")
}

@Composable
internal fun AdventureScreen(game: Game, onHome: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val pack = remember(game, assets) { loadAdventurePack(assets, game) }
    fun nextSeed() = DealHistory.dealFresh("${game.name}:$level",
        signature = { rounds -> rounds.first().opening }, build = { pack.deal(level, it) }).first
    var seed by rememberSaveable { mutableIntStateOf(nextSeed()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val boards = remember(seed, pack, level) { pack.deal(level, seed) }
    val voice = pack.pronunciations
    // Keep committed speech alive when the timer advances to another customer or story.
    val previews = remember(boards, pack) {
        boards.flatMap { board ->
            val steps = if (board is RoomBoard) board.instructions.indices else 0..0
            val lines = steps.flatMap(board::prompt).map(voice::getValue)
            lines + board.previews(pack).map(voice::getValue) + lines.flatMap { it.eachWord() } +
                board.choices.flatMap { pack.selection(board, it) }
        }.associateWith { it }
    }
    val initial = remember(boards) { boards.first().prompt(0).map(voice::getValue) }
    val reader = rememberBoardReader(previews, initial + retry)
    val stage = index
    val deal = seed
    val board = boards[stage]
    val last = stage == boards.lastIndex
    key(deal, stage) {
        var play by rememberSaveable { mutableStateOf(AdventurePlay()) }
        var studying by rememberSaveable { mutableStateOf(false) }
        if (studying) StudyUnit(game) { studying = false }
        val hint = remember { TimedHint(if (board is StoryBoard) 12000 else 6000) }
        LaunchedEffect(hint.visible) {
            if (hint.visible) {
                delay(hint.durationMillis)
                hint.dismiss()
            }
        }

        val lines = remember(board, play.step) { board.prompt(play.step).map(voice::getValue) }
        AutoReadQuestion(reader, lines.first(), play.step, reader.soundOn && !studying && !play.solved, lines.drop(1))
        fun replay() = reader.readPrompt(lines.first(), lines.drop(1), alternate = true)
        fun advance() {
            if (!play.solved || stage != index || seed != deal || studying) return
            if (last) {
                seed = nextSeed()
                index = 0
            } else index++
        }
        fun update(next: AdventurePlay, selection: List<Reading> = emptyList()) {
            if (play.solved || stage != index || seed != deal || studying || next === play) return
            if (next.solved || next.step != play.step) hint.dismiss()
            if (next.wrong) Analytics.visit.mistake()
            if (selection.isNotEmpty() || next.wrong || next.solved || next.step != play.step) {
                reader.commit(if (next.wrong) selection + retry else selection, Applause.forCompletion(next.solved, last))
            }
            play = next
        }
        fun choose(item: String) {
            val next = play.choose(board, item)
            if (next === play) return
            val deselected = board is RoomBoard && next.picks.isEmpty()
            update(next, if (deselected) emptyList() else pack.selection(board, item))
        }
        fun place(item: String, position: Position) {
            if (board !is RoomBoard) return
            val next = play.place(board, item, position)
            if (next === play) return
            update(next, pack.placement(play, item))
        }
        fun check() {
            if (play.canCheck(board)) update(play.check(board))
        }
        val keys = Modifier.gameKeys(stage,
            onNumber = { play.available(board).getOrNull(it)?.let(::choose) },
            onLetter = if (board !is RoomBoard) null else { slot ->
                val item = play.picks.singleOrNull()
                val position = board.places.getOrNull(slot)
                if (item != null && position != null) place(item, position)
            }, onEnter = if (play.solved) ::advance else ::check)
        BoxWithConstraints(Modifier.fillMaxSize().then(keys), contentAlignment = Alignment.TopCenter) {
            val gap = if (maxHeight < 510.dp) 5.dp else 10.dp
            val reveal = hint.visible || play.solved
            val height = maxHeight
            Column(Modifier.widthIn(max = 900.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = height).padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                GameHeader(game, stage + 1, boards.size, onHome, onHint = hint::toggle,
                    hintVisible = hint.visible, hintEnabled = !play.solved, onStudy = { reader.stop(); studying = true })
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    val heading = when (board) {
                        is RoomBoard -> "הניחו את החפץ במקום המתאים"
                        is StoryBoard -> if (play.step == 0) "בחרו את התמונה המתאימה" else "סדרו את התמונות לפי הסיפור"
                        is ShopBoard -> "הכינו את הסל ללקוח"
                    }
                    val prompt = if (board is StoryBoard && level == Difficulty.TEEN && !reveal &&
                        reader.soundOn && !reader.failed) {
                        emptyList()
                    } else lines
                    AdventurePrompt(heading, board, play, reader, prompt, pack.rtl, height, ::replay)
                    if (reveal) Text(board.meaning(play.step), Modifier.testTag("language-meaning"),
                        textAlign = TextAlign.Center, fontFamily = Body, fontWeight = FontWeight.Bold,
                        color = Teal, fontSize = 18.sp)
                    when (board) {
                        is RoomBoard -> Room(board, play, pack, reader, (height - 210.dp).coerceAtLeast(202.dp),
                            ::choose, onPlace = ::place)
                        is StoryBoard -> StoryPictures(board, play, pack, reader, height, ::choose)
                        is ShopBoard -> Market(board, play, pack, reader, height, ::choose)
                    }
                    if (!play.solved && (board is ShopBoard || (board is StoryBoard && play.step > 0))) {
                        val shopping = board is ShopBoard
                        Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Control(if (shopping) "הגשה" else "בדיקה", "language-check", play.canCheck(board),
                                primary = true, action = ::check)
                            Control("ביטול", "language-undo", play.picks.isNotEmpty()) { update(play.undo()) }
                            if (shopping) Control("ריקון הסל", "language-clear", play.picks.isNotEmpty()) {
                                update(play.undo(clear = true))
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.widthIn(max = 475.dp).fillMaxWidth().heightIn(min = 54.dp).padding(top = gap),
                    contentAlignment = Alignment.Center) {
                    when {
                        play.solved && !studying -> AdvanceButton(if (last) "משחק נוסף" else when (board) {
                            is RoomBoard -> "למשימה הבאה"
                            is StoryBoard -> "לסיפור הבא"
                            is ShopBoard -> "ללקוח הבא"
                        }, last, stage, if (last) "replay-rounds" else "next-round", ::advance)
                        play.wrong -> RetryMessage(reader.highlightFor(retry))
                        !reader.soundOn || reader.failed -> Footer("להצגת התרגום לחצו על רמז")
                        board is RoomBoard -> Footer("גררו חפץ או הקישו עליו ואז על מקומו")
                        board is StoryBoard -> Footer("לחיצה ארוכה על תמונה משמיעה את המשפט")
                        else -> Footer("הקישו על פריט כדי להוסיף אותו לסל")
                    }
                }
            }
        }
    }
}

@Composable
private fun Footer(text: String) {
    Text(text, color = Teal, fontFamily = Body, fontSize = 16.sp, textAlign = TextAlign.Center)
}

@Composable
private fun AdventurePrompt(
    heading: String, board: AdventureBoard, play: AdventurePlay, reader: BoardReader<Reading>,
    lines: List<Reading>, rtl: Boolean, height: Dp, replay: () -> Unit,
) {
    val compact = height < 520.dp
    val shop = board is ShopBoard
    val step = if (board is RoomBoard && board.instructions.size > 1)
        " · ${play.step + 1} מתוך ${board.instructions.size}" else ""
    BasicText(heading + step, Modifier.testTag("adventure-heading")
        .clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה חוזרת", onClick = replay),
        maxLines = 1, autoSize = TextAutoSize.StepBased(14.sp, if (compact) 19.sp else 23.sp),
        style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.ExtraBold))
    Row(Modifier.fillMaxWidth().testTag("language-replay")
        .clickable(enabled = reader.soundOn, onClickLabel = "הקראה חוזרת", role = Role.Button, onClick = replay)
        .wordActions(lines.map { it.text }.takeIf { reader.soundOn }.orEmpty()) { line, word -> reader.previewWord(lines[line], word) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        if (shop) Image(painterResource(R.drawable.lang_customer), "הלקוח",
            Modifier.size((height * .18f).coerceIn(76.dp, 154.dp)))
        val shape = if (shop) RoundedCornerShape(4.dp, 22.dp, 22.dp, 22.dp) else RoundedCornerShape(22.dp)
        Row(Modifier.weight(1f, fill = false).clip(shape)
            .background(if (board is StoryBoard) Color(0xFFE4F1FF) else Color(0xFFFFE8B7))
            .heightIn(min = 50.dp).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (reader.soundOn) SpeakerIcon()
            if (lines.isEmpty()) Footer("הקשיבו לסיפור · רמז יציג את הכתוב")
            else Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                lines.forEachIndexed { index, line ->
                    val question = board is StoryBoard && line.text == board.story.question
                    val visible = readAlong(line.text, reader.highlightFor(line))
                    val lineHeight = when {
                        board is StoryBoard -> (height * .06f).coerceIn(36.dp, 66.dp)
                        shop && lines.size > 1 -> (height * .09f).coerceIn(48.dp, 80.dp)
                        else -> Dp.Infinity
                    }
                    ReadAlongText(visible, Modifier.heightIn(max = lineHeight)
                        .testTag("adventure-line-$index").clearAndSetSemantics { text = visible },
                        maxLines = 2, autoSize = TextAutoSize.StepBased(12.sp, when {
                            compact -> 18.sp
                            board is StoryBoard -> 21.sp
                            else -> 25.sp
                        }), style = TextStyle(color = if (question) Teal else Ink, fontFamily = Body,
                            fontWeight = if (question) FontWeight.ExtraBold else FontWeight.Bold,
                            textAlign = TextAlign.Center, textDirection = if (rtl) TextDirection.Rtl else TextDirection.Ltr),
                        onWord = { word: Int -> reader.previewWord(line, word) }.takeIf { reader.soundOn })
                }
            }
        }
    }
}

@Composable
internal fun RowScope.Control(
    label: String, tag: String, enabled: Boolean, primary: Boolean = false, action: () -> Unit,
) {
    val filled = primary && enabled
    Pressable(Modifier.weight(1f), if (filled) Teal else Color.White,
        if (enabled) Teal else Color(0xFFDED5C1), enabled, tag, onClick = action) {
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
            BasicText(label, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 19.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    color = if (filled) Color.White else if (enabled) Teal else Color(0xFF857D6A),
                    textDirection = TextDirection.Content))
        }
    }
}
