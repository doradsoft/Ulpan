package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.puzzleArea
import com.doradsoft.ulpan.speech.answerClick

@Composable
internal fun WarehouseBoard(round: WarehouseRound, solved: Boolean, walk: (WarehouseStep) -> Unit, say: (String) -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        if (round.delivery) Shelves(round, say) else Row(Modifier.widthIn(max = 380.dp).fillMaxWidth().height(58.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            for (mode in listOf(false, true)) {
                val active = mode == round.wordMode
                val tag = if (mode) "warehouse-words" else "warehouse-boxes"
                Pressable(Modifier.weight(1f), if (active) Teal else Color.White, Teal,
                    enabled = !solved, tag = tag, onClick = { round.choose(mode) }) {
                    Box(Modifier.fillMaxWidth().height(45.dp).semantics { selected = active },
                        contentAlignment = Alignment.Center) {
                        WarehouseText(if (mode) "השלמת מילים" else "ארגזים", if (active) Color.White else Teal)
                    }
                }
            }
        }
        if (!round.delivery && round.wordMode) WarehousePassage(round)
        BoxWithConstraints(Modifier.widthIn(max = 590.dp).weight(1f, fill = false).aspectRatio(1f)) {
            val layout = remember(constraints, round) {
                WarehouseLayout(round.map.side, constraints.maxWidth.toFloat())
            }
            WarehouseGrid(round, layout, solved, walk)
        }
        WarehouseControls(round, solved, walk)
    }
}

@Composable
private fun WarehouseText(label: String, ink: Color, modifier: Modifier = Modifier, max: Int = 20) {
    BasicText(label, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, max.sp, .5.sp),
        style = TextStyle(color = ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}

@Composable
private fun Shelves(round: WarehouseRound, say: (String) -> Unit) {
    Row(Modifier.widthIn(max = 580.dp).fillMaxWidth().height(66.dp).padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        round.equipment.forEachIndexed { index, item ->
            val here = round.atTarget(index)
            val tint = when {
                here == null -> Color(0xFFF9EEDC)
                round.mismatch(index) -> Color(0xFFFFD6D0)
                else -> Color(0xFFCBEFDF)
            }
            Column(Modifier.weight(1f).fillMaxHeight().background(tint, RoundedCornerShape(12.dp))
                .testTag("warehouse-shelf-$index").answerClick(onPreview = { say(item.shelf) }) { say(item.shelf) }
                .padding(horizontal = 5.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                WarehouseText("${index + 1} · ${item.shelf}", Teal)
                if (here != null) WarehouseText(here, Ink, max = 15)
            }
        }
    }
}

@Composable
private fun WarehousePassage(round: WarehouseRound) {
    val verse = checkNotNull(round.verse)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        WarehouseText(verse.source, Teal, Modifier.testTag("warehouse-source").semantics { heading() }, 17)
        FlowRow(Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            verse.words.forEachIndexed { index, word ->
                val target = round.holes.indexOf(index)
                if (target < 0) {
                    WarehouseText(word, Ink, Modifier.align(Alignment.CenterVertically), 21)
                } else {
                    val placed = round.atTarget(target)
                    val wrong = round.mismatch(target)
                    val fill = when {
                        wrong -> Color(0xFFFFDDDA)
                        placed != null -> Color(0xFFCFF3D9)
                        else -> Color(0xFFFFE6AD)
                    }
                    val description = when {
                        wrong -> "מילה במקום שגוי"
                        placed != null -> "מילה במקום הנכון"
                        else -> "מילה חסרה"
                    }
                    WarehouseText(placed ?: "${target + 1}", if (wrong) Color(0xFFA22119) else Ink,
                        Modifier.align(Alignment.CenterVertically).testTag("warehouse-hole-$target")
                            .semantics { stateDescription = description }
                            .background(fill, RoundedCornerShape(8.dp))
                            .widthIn(min = 38.dp).padding(horizontal = 7.dp, vertical = 2.dp), 21)
                }
            }
        }
    }
}

@Composable
private fun WarehouseGrid(
    round: WarehouseRound, layout: WarehouseLayout, solved: Boolean, walk: (WarehouseStep) -> Unit,
) {
    val perform by rememberUpdatedState(walk)
    val map = round.map
    val position = round.position
    Box(Modifier.fillMaxSize().testTag("warehouse-grid").pointerInput(layout, position, solved) {
        if (solved) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var swiping = false
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                val delta = change.position - down.position
                if (swiping || delta.getDistance() > viewConfiguration.touchSlop) {
                    change.consume()
                    swiping = true
                    if (!change.pressed && delta.getDistance() > viewConfiguration.touchSlop) {
                        WarehouseStep.swipe(delta.x, delta.y)?.let(perform)
                    }
                }
                if (!change.pressed) break
            }
        }
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) { warehouseArt(round, layout) }
        for (cell in 0 until map.side * map.side) {
            if (!map.floor(cell)) continue
            val area = layout.cell(cell)
            val target = map.targets.indexOf(cell)
            val box = position.boxes.indexOf(cell)
            val word = round.words.getOrNull(box)
            val token = when {
                box >= 0 -> word ?: "ארגז"
                cell == position.player -> "המחסנאי"
                else -> "משבצת פנויה"
            }
            val destination = when {
                target < 0 -> ""
                round.delivery -> " מדף ${round.equipment[target].shelf}"
                round.wordMode -> " יעד ${target + 1}"
                else -> " יעד"
            }
            val step = WarehouseStep.entries.firstOrNull { map.adjacent(position.player, it) == cell }
            val possible = step != null && map.move(position, step) != null && !solved
            Box(puzzleArea(area).testTag("warehouse-cell-$cell").semantics {
                contentDescription = "$token$destination, שורה ${cell / map.side + 1}, טור ${cell % map.side + 1} משמאל"
            }.then(if (possible) Modifier.clickable(role = Role.Button, onClickLabel = step?.label) {
                step?.let(perform)
            } else Modifier), contentAlignment = Alignment.Center) {
                if (word != null) {
                    Box(Modifier.fillMaxWidth(.81f).fillMaxHeight(.48f), contentAlignment = Alignment.Center) {
                        WarehouseText(round.equipment.getOrNull(box)?.icon ?: word, Color(0xFF573319), Modifier.testTag("warehouse-label-$box"), 26)
                    }
                }
                if (target >= 0 && round.wordMode) {
                    val covered = box >= 0 || cell == position.player
                    val badge = if (covered) Modifier.align(AbsoluteAlignment.TopRight).fillMaxSize(.34f)
                        .background(Teal, RoundedCornerShape(5.dp)) else Modifier.fillMaxSize(.64f)
                    Box(badge, contentAlignment = Alignment.Center) {
                        WarehouseText("${target + 1}", if (covered) Color.White else Ink,
                            Modifier.testTag("warehouse-target-$target"), if (covered) 15 else 24)
                    }
                }
            }
        }
    }
}

@Composable
private fun WarehouseControls(round: WarehouseRound, solved: Boolean, walk: (WarehouseStep) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.widthIn(max = 490.dp).fillMaxWidth().height(66.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            for (step in listOf(WarehouseStep.LEFT, WarehouseStep.UP, WarehouseStep.DOWN, WarehouseStep.RIGHT)) {
                val active = !solved && round.map.move(round.position, step) != null
                val guide = step == round.guide
                val fill = if (guide) Color(0xFFFFD569) else if (active) Teal else Color(0xFFE1E9E5)
                val ink = if (guide) Ink else if (active) Color.White else Color(0xFF859690)
                Pressable(Modifier.weight(1f), fill, if (active) Ink else Color(0xFFBBCAC4), active,
                    "warehouse-${step.code}", onClick = { walk(step) }) {
                    Canvas(Modifier.fillMaxWidth().height(47.dp).semantics { contentDescription = step.label }) {
                        warehouseArrow(step, center, size.minDimension * .54f, ink)
                    }
                }
            }
            @Composable fun RowScope.Action(text: String, tag: String, highlight: Boolean, onClick: () -> Unit) {
                val active = round.canUndo && !solved
                val fill = if (highlight) Color(0xFFFFD569) else if (active) Color(0xFFFFEABA) else Color(0xFFF1F0E9)
                Pressable(Modifier.weight(1.28f), fill, if (active) Color(0xFFDAA541) else Color(0xFFC5CFC9),
                    active, tag, onClick) {
                    Box(Modifier.fillMaxWidth().height(47.dp).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                        WarehouseText(text, if (active) Ink else Color(0xFF60736C), max = 18)
                    }
                }
            }
            Action("ביטול", "warehouse-undo", round.suggestUndo, round::undo)
            Action("מהתחלה", "warehouse-reset", false, round::reset)
        }
    }
}
