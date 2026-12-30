package com.doradsoft.ulpan.language

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import com.doradsoft.ulpan.writing.ExerciseEditor
import com.doradsoft.ulpan.writing.rememberExerciseDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
internal fun LanguageScreen(game: Game, onHome: () -> Unit, level: Difficulty, today: HebrewDay) {
    val assets = LocalContext.current.assets
    val pack = remember(game, assets) { loadLanguagePack(assets, game) }
    // Only packs without bundled pronunciations need an installed speech engine.
    val voice = if (pack.pronunciations.isEmpty()) rememberLanguageVoice(pack.locale) else null
    fun deal(seed: Int) = dealLesson(pack.deck, level, pack.entries, today, seed)
    fun nextSeed() = DealHistory.dealFresh("${game.name}:$level",
        signature = { rounds -> rounds.joinToString("|") { it.target.text } }, build = ::deal).first
    var seed by rememberSaveable { mutableIntStateOf(nextSeed()) }
    var progress by rememberSaveable { mutableStateOf(LessonProgress()) }
    val main = remember(seed) { deal(seed) }
    // The advance timer can change the exercise before a rapid series of selections finishes.
    // Keep the reader for the deal, preparing only the words on these boards.
    val previews = remember(main, pack) {
        main.flatMap { round ->
            val prompt = pack.pronunciations[round.target.text]
            round.pictures.map { pack.readings.getValue(it.he) } +
                round.tiles.flatMap { pack.tileReadings(round.target, it) } +
                listOfNotNull(prompt, pack.instructions[round.mode]) + prompt?.eachWord().orEmpty()
        }.associateWith { it }
    }
    val reader = rememberBoardReader(previews, listOfNotNull(pack.pronunciations[main.first().target.text], retry))
    val review = remember(seed, progress.missed) { progress.review(main, pack.entries, seed) }
    val index = progress.index
    val reviewing = index >= main.size
    val exercise = if (reviewing) review[index - main.size] else main[index]
    val total = main.size + review.size
    val last = index == total - 1
    val stageSeed = seed
    key(seed, index) {
        val solved = progress.solved
        val target = exercise.target
        val mode = exercise.mode
        val focus = LocalFocusManager.current
        var studying by rememberSaveable { mutableStateOf(false) }
        if (studying) StudyUnit(game) { studying = false }
        val instruction = pack.instructions.getValue(mode)
        val prompt = pack.pronunciations[target.text]
        val hint = remember { TimedHint(6000) }
        var incorrect by rememberSaveable { mutableStateOf(false) }
        var wrongPicture by rememberSaveable { mutableIntStateOf(-1) }
        val draft = rememberExerciseDraft()
        var order by rememberSaveable { mutableStateOf(emptyList<Int>()) }
        LaunchedEffect(hint.visible) {
            if (hint.visible) {
                delay(hint.durationMillis)
                hint.dismiss()
            }
        }

        val lifecycle = LocalLifecycleOwner.current.lifecycle
        val sound = LocalGameOptions.current.soundOn
        fun pronounce(text: String) {
            if (sound && !studying) {
                if (voice != null) {
                    reader.stop()
                    voice.play(text)
                } else pack.pronunciations[text]?.let { reader.preview(it) }
            }
        }
        fun recite(replay: Boolean) {
            if (!sound || studying) return
            if (voice != null) {
                reader.stop()
                voice.recite(target.text, replay)
            } else prompt?.let { reader.readPrompt(it, emptyList(), onlyIfIdle = !replay, alternate = replay) }
        }
        fun pronounceWord(index: Int) {
            if (prompt == null) pronounce(target.text.split(' ')[index])
            else if (!studying) reader.previewWord(prompt, index)
        }
        var announced by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(voice, sound, lifecycle, studying, solved) {
            if (!announced && sound && !studying && !solved) {
                lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
                announced = true
                recite(replay = false)
            }
        }

        fun submit(correct: Boolean, meaning: Reading? = null) {
            if (progress.solved || progress.index != index || seed != stageSeed || studying) return
            progress = progress.answer(correct, main.size)
            incorrect = !correct
            if (correct) {
                if (mode == Mode.SPELL) {
                    draft.lock()
                    focus.clearFocus()
                }
                hint.dismiss()
            } else Analytics.visit.mistake()
            voice?.stop()
            val finished = index + 1 == main.size + progress.missed.size
            val applause = Applause.forCompletion(correct, finished)
            val response = if (correct) null else retry
            if (voice == null) reader.commit(listOfNotNull(meaning, response), applause)
            else reader.read(null, response, applause)
        }
        fun advance() {
            if (!progress.solved || progress.index != index || seed != stageSeed) return
            if (last) {
                seed = nextSeed()
                progress = LessonProgress()
            } else progress = progress.copy(index = index + 1, solved = false)
        }
        fun choose(slot: Int) {
            if (progress.solved || studying || progress.index != index || seed != stageSeed) return
            when (mode) {
                Mode.PICTURE -> exercise.pictures.getOrNull(slot)?.let {
                    wrongPicture = if (it == target) -1 else slot
                    submit(it == target, pack.readings[it.he])
                }
                Mode.SENTENCE -> if (slot in exercise.tiles.indices && slot !in order) {
                    order = order + slot
                    incorrect = false
                    val tile = exercise.tiles[slot]
                    if (voice == null) reader.commit(pack.tileReadings(target, tile)) else pronounce(tile)
                    if (exercise.matches(order)) submit(true)
                }
                Mode.SPELL -> Unit
            }
        }
        fun checkSentence() {
            if (!incorrect && order.size == exercise.tiles.size) submit(exercise.matches(order))
        }
        val keys = if (mode == Mode.SPELL) Modifier else Modifier.gameKeys(index, onNumber = ::choose,
            onEnter = when {
                solved -> ::advance
                mode == Mode.SENTENCE -> ::checkSentence
                else -> null
            })
        BoxWithConstraints(Modifier.fillMaxSize().then(keys), contentAlignment = Alignment.TopCenter) {
            val compact = maxHeight < 490.dp
            val gap = if (compact) 5.dp else 12.dp
            val available = maxHeight
            Column(Modifier.widthIn(max = 900.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                GameHeader(game, index + 1, total, onHome, onHint = hint::toggle, hintVisible = hint.visible,
                    hintEnabled = !solved, onStudy = { voice?.stop(); reader.stop(); studying = true })
                if (reviewing) Text("חזרה", Modifier.testTag("language-review"), color = Teal, fontFamily = Body,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (!solved) QuestionSign(reader, instruction, Modifier.fillMaxWidth(), beforeReplay = { voice?.stop() })
                else Text(if (last) "יישר כוח! סיימתם את השיעור" else "כל הכבוד!",
                    Modifier.heightIn(min = 48.dp).padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    fontWeight = FontWeight.Bold, fontFamily = Body, fontSize = 22.sp, color = Teal)
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if (mode != Mode.PICTURE) {
                        Cue(target, if (mode == Mode.SENTENCE) 76.dp else (available * .23f).coerceIn(64.dp, 190.dp))
                    }
                    val model = mode == Mode.PICTURE || level == Difficulty.BIG || hint.visible || solved
                    val letter = if (mode == Mode.SPELL && hint.visible)
                        target.text.commonPrefixWith(draft.text.trim(), ignoreCase = true).length else null
                    val highlight = prompt?.let(reader::highlightFor) ?: letter?.let { it..it }
                    val unavailable = voice?.unavailable ?: (prompt == null || reader.failed)
                    Target(pack, target.text.takeIf { model }, highlight, sound, unavailable,
                        onWord = ::pronounceWord) { recite(replay = true) }
                    when (mode) {
                        Mode.PICTURE -> Pictures(exercise, available, hint.visible, solved, wrongPicture, ::choose) {
                            voice?.stop()
                            reader.preview(pack.readings.getValue(it.he))
                        }
                        Mode.SPELL -> ExerciseEditor(draft, target.text, solved, incorrect, available < 710.dp, reader,
                            onEdit = {
                                incorrect = false
                                if (exercise.matches(it)) submit(true, pack.spellingMeaning(it))
                            }, onCheck = {
                                val text = draft.text
                                if (!incorrect && text.isNotBlank() && !exercise.matches(text)) {
                                    submit(false, pack.spellingMeaning(text))
                                }
                            })
                        Mode.SENTENCE -> Sentence(pack, exercise, order, solved, incorrect, hint.visible,
                            onPick = ::choose, onUndo = { order = order.dropLast(1); incorrect = false },
                            onSpeak = ::pronounce, onCheck = ::checkSentence)
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.widthIn(max = 430.dp).fillMaxWidth().heightIn(min = 64.dp).padding(top = gap),
                    contentAlignment = Alignment.Center) {
                    when {
                        solved && !studying -> AdvanceButton(when {
                            last -> "משחק נוסף"
                            mode == Mode.SENTENCE -> "למשפט הבא"
                            else -> "לתרגיל הבא"
                        }, last || mode == Mode.SPELL, index, if (last) "replay-rounds" else "next-round", ::advance)
                        incorrect -> RetryMessage(reader.highlightFor(retry))
                        mode == Mode.PICTURE && sound -> Text("לחיצה ארוכה על תמונה משמיעה את שמה בעברית",
                            color = Teal, fontFamily = Body, fontSize = 16.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun Target(pack: LanguagePack, model: String?, highlight: IntRange?, sound: Boolean, unavailable: Boolean,
                   onWord: (Int) -> Unit, replay: () -> Unit) {
    val phrase = model?.takeIf { sound && ' ' in it }
    Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFE8B7)).testTag("language-replay")
        .clickable(enabled = sound, role = Role.Button, onClickLabel = "האזנה ב${pack.label}", onClick = replay)
        .wordActions(listOfNotNull(phrase)) { _, word -> onWord(word) }
        .heightIn(min = 52.dp).padding(horizontal = 18.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (sound && !unavailable) SpeakerIcon()
        if (model != null) {
            val visible = readAlong(model, highlight?.takeIf { it.last < model.length })
            ReadAlongText(visible, Modifier.weight(1f, fill = false).testTag("language-model")
                .clearAndSetSemantics { text = visible },
                maxLines = wordLines(model), autoSize = TextAutoSize.StepBased(12.sp, 29.sp),
                style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, textDirection = if (pack.rtl) TextDirection.Rtl else TextDirection.Ltr),
                onWord = onWord.takeIf { phrase != null })
        } else Text(when {
            !sound -> "הקול מושתק · רמז יציג את הכתוב"
            unavailable -> "להצגת הכתוב לחצו על רמז"
            else -> "האזנה ב${pack.label}"
        }, fontFamily = Body, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
    if (sound && unavailable) Text("הקראה ב${pack.label} אינה זמינה במכשיר", color = Ink, fontFamily = Body, fontSize = 15.sp)
}

@Composable
private fun Pictures(exercise: Exercise, available: Dp, hint: Boolean, solved: Boolean, wrong: Int,
                     choose: (Int) -> Unit, preview: (Entry) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val count = exercise.pictures.size
        val widePainting = exercise.target.source.isNotEmpty() && available >= 650.dp
        val columns = if (maxWidth >= 650.dp && !widePainting) count else minOf(2, count)
        val rows = (count + columns - 1) / columns
        val width = ((maxWidth - 12.dp * (columns - 1)) / columns).coerceAtMost(330.dp)
        val limit = when {
            exercise.target.source.isNotEmpty() -> width * .63f + 38.dp
            rows == 1 -> 310.dp
            else -> 235.dp
        }
        val height = ((available - 270.dp) / rows).coerceIn(102.dp, limit.coerceAtLeast(102.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            exercise.pictures.indices.chunked(columns).forEach { slots ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                    slots.forEach { slot ->
                        val item = exercise.pictures[slot]
                        val reveal = (solved || hint) && item == exercise.target
                        val fill = when {
                            reveal -> if (solved) Color(0xFFD7F0E7) else Color(0xFFFFE8B7)
                            wrong == slot -> Color(0xFFFFE1D9)
                            else -> Color.White
                        }
                        val edge = when {
                            reveal -> if (solved) Teal else Color(0xFFBD8118)
                            wrong == slot -> Color(0xFFAB351D)
                            else -> Color(0xFF9BBCBD)
                        }
                        Pressable(Modifier.size(width, height), fill, edge, !solved, "language-picture-$slot",
                            onClick = { choose(slot) }, onPreview = { preview(item) }) {
                            if (item.source.isEmpty()) Illustration(item, Modifier.fillMaxSize().padding(7.dp))
                            else Column(Modifier.fillMaxSize().padding(7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Illustration(item, Modifier.fillMaxWidth().weight(1f))
                                Text(item.he, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp, textAlign = TextAlign.Center)
                            }
                            Text((slot + 1).toString(), Modifier.align(Alignment.TopStart).padding(8.dp)
                                .background(Paper, RoundedCornerShape(12.dp)).padding(horizontal = 7.dp),
                                fontFamily = Body, color = Teal, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
    if (solved || hint) Text(listOf(exercise.target.he, exercise.target.source).filter { it.isNotBlank() }
        .joinToString(" · "), Modifier.testTag("language-meaning"), color = Teal, fontFamily = Body,
        fontWeight = FontWeight.Bold, fontSize = 21.sp, textAlign = TextAlign.Center)
}

@Composable
private fun Cue(entry: Entry, height: Dp) {
    BoxWithConstraints(Modifier.widthIn(max = 560.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
        val ratio = if (entry.source.isEmpty()) 1f else 1.3f
        val width = minOf(height * ratio, maxWidth * .48f)
        Row(Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White)
            .padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Illustration(entry, Modifier.size(width, width / ratio))
            Text(entry.he, Modifier.weight(1f, fill = false).testTag("language-cue"), fontFamily = Body, color = Ink,
                fontWeight = FontWeight.Bold, fontSize = 24.sp, textAlign = TextAlign.Center)
        }
    }
}

@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
internal fun Illustration(entry: Entry, modifier: Modifier, description: String? = entry.he) {
    val context = LocalContext.current
    val art = remember(entry.art) { context.resources.getIdentifier(entry.art, "drawable", context.packageName) }
    Image(painterResource(art), description, modifier.clip(RoundedCornerShape(13.dp)),
        contentScale = ContentScale.Fit)
}
