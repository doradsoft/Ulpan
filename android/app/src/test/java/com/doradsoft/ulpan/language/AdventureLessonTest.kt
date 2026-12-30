package com.doradsoft.ulpan.language

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.*
import org.junit.Test

class AdventureLessonTest {
    private val ids = List(16) { "word$it" }
    private val bank = AdventurePack(Adventure.ROOM, false, emptyMap(),
        ids.associateWith { Entry("he $it", it, "art_$it") },
        ids.flatMap { item -> Position.entries.map { Instruction(item, it, "$item $it", "he $item $it") } },
        ids.dropLast(3).flatMap { item ->
            (1..4).map { Request(item, it, "$it $item", "he $it $item", item, it.toString()) }
        },
        List(6) { index ->
            val scenes = ids.drop(index).take(3).associateWith { Entry("he $it", "see $it", it) }
            Story("story$index", "title$index", "he $index", "what $index?", "מה?", scenes.keys.elementAt(index % 3), scenes)
        })

    @Test fun aMissDescribesTheSelectedSceneEvenWhenItsItemAlsoExistsInTheWordBank() {
        val story = bank.stories.first()
        val wrong = story.scenes.keys.first { it != story.answer }
        val scene = story.scenes.getValue(wrong).copy(he = "ספל נופל")
        val withScene = story.copy(scenes = story.scenes + (wrong to scene))
        val board = StoryBoard(withScene, withScene.scenes.keys.toList(), emptyList())
        val translation = Reading("ספל נופל", "sefel nofel")
        val pack = bank.copy(readings = mapOf(scene.he to translation))
        assertTrue(AdventurePlay().choose(board, wrong).wrong)
        assertEquals(listOf(translation), pack.selection(board, wrong))
    }

    @Test fun roomItemIsTranslatedOnceForTapThenPlaceAndOnceForEachDirectDropOrPurchase() {
        val board = bank.deal(Difficulty.BIG, 1).first() as RoomBoard
        val id = board.choices.first { it != board.instructions.first().item }
        val word = bank.words.getValue(id)
        val english = Reading(word.text, "kʌp", speaker = "ljspeech")
        val meaning = Reading(word.he, "se fel")
        val pack = bank.copy(pronunciations = mapOf(word.text to english), readings = mapOf(word.he to meaning))
        val start = AdventurePlay()
        val picked = start.choose(board, id)
        assertEquals(listOf(english, meaning), pack.selection(board, id))
        assertTrue(pack.placement(picked, id).isEmpty())
        assertEquals(listOf(meaning), pack.placement(start, id))
        val miss = picked.place(board, id, board.places.first())
        assertTrue(miss.wrong)
        assertEquals(listOf(meaning), pack.placement(miss, id))
        val shop = ShopBoard(bank.shop.take(1), listOf(id))
        val basket = start.choose(shop, id).choose(shop, id)
        assertEquals(listOf(english, meaning, english, meaning), basket.picks.flatMap { pack.selection(shop, it) })
    }

    @Test fun everyLevelHasFreshDeterministicBoardsWithTheRightNumberOfPicturesAndCommands() {
        for (activity in Adventure.entries) for (level in Game.LANG_ROOM.levels) {
            val pack = bank.copy(activity = activity)
            val openings = mutableSetOf<String>()
            val slots = level.ordinal + 1
            val lines = if (level == Difficulty.TEEN) 2 else 1
            repeat(60) { seed ->
                val boards = pack.deal(level, seed)
                openings += boards.first().opening
                assertEquals(boards, pack.deal(level, seed))
                assertEquals(if (activity == Adventure.STORY) slots else slots + 1, boards.size)
                assertEquals(boards.size, boards.distinctBy { it.opening }.size)
                for (board in boards) {
                    assertEquals(board.choices.size, board.choices.distinct().size)
                    when (board) {
                        is RoomBoard -> {
                            assertEquals(slots, board.choices.size)
                            assertEquals(Position.entries.take(slots), board.places)
                            assertEquals(lines, board.instructions.distinctBy { it.item }.size)
                            assertEquals(lines, board.instructions.distinctBy { it.place }.size)
                            board.instructions.forEachIndexed { step, line ->
                                assertTrue(line.place in board.places && line.item in board.choices)
                                assertEquals(listOf(line.text), board.prompt(step))
                                assertEquals(line.he, board.meaning(step))
                            }
                        }
                        is ShopBoard -> {
                            assertEquals(slots, board.choices.size)
                            assertTrue(board.choices.all { id -> bank.shop.any { it.item == id } })
                            assertEquals(lines, board.requests.distinctBy { it.item }.size)
                            assertTrue(board.requests.all { it.item in board.choices && it.count in 1..slots })
                            assertEquals(board.requests.map { it.text }, board.prompt(0))
                            assertEquals(board.requests.map { it.he }, board.meaning(0).lines())
                        }
                        is StoryBoard -> {
                            val story = board.story
                            assertEquals(story.scenes.keys, board.choices.toSet())
                            assertNotEquals(story.scenes.keys.toList(), board.choices)
                            assertEquals(story.scenes.values.map { it.text } + story.question, board.prompt(0))
                            assertEquals(story.he + "\n" + story.questionHe, board.meaning(0))
                            if (level == Difficulty.LITTLE) assertTrue(board.sequence.isEmpty()) else {
                                assertEquals(story.scenes.keys, board.sequence.toSet())
                                assertNotEquals(story.scenes.keys.toList(), board.sequence)
                                assertNotEquals(board.choices, board.sequence)
                                assertEquals(story.scenes.values.map { it.text }, board.prompt(1))
                                assertEquals(story.he, board.meaning(1))
                            }
                        }
                    }
                }
            }
            assertTrue(openings.size >= 4)
        }
    }

    @Test fun onlyMatchingObjectAndPlaceAdvanceAndTheFirstResultStaysPut() {
        val start = AdventurePlay()
        for (level in Game.LANG_ROOM.levels) for (round in bank.deal(level, 11)) {
            val board = round as RoomBoard
            board.instructions.forEachIndexed { step, instruction ->
                val current = AdventurePlay(step)
                val already = board.instructions.take(step)
                for (id in board.choices) for (place in board.places) {
                    val tapped = current.choose(board, id)
                    val after = tapped.place(board, id, place)
                    when {
                        already.any { it.item == id || it.place == place } -> assertEquals(tapped, after)
                        id != instruction.item || place != instruction.place -> assertTrue(after.wrong && !after.solved)
                        step < board.instructions.lastIndex -> assertEquals(AdventurePlay(1), after)
                        else -> {
                            assertTrue(after.solved)
                            assertEquals(after, after.choose(board, id))
                            assertEquals(after, after.place(board, id, place))
                        }
                    }
                }
            }
            assertEquals(start, start.choose(board, "unknown"))
        }
    }

    @Test fun storyComprehensionUsesSceneIdsAndOnlyChronologicalOrderPasses() {
        for (level in Game.LANG_STORY.levels) for (story in bank.stories) {
            val sceneIds = story.scenes.keys.toList()
            val board = StoryBoard(story, sceneIds.reversed(),
                if (level == Difficulty.LITTLE) emptyList() else sceneIds.reversed())
            val miss = AdventurePlay().choose(board, sceneIds.first { it != story.answer })
            assertTrue(miss.wrong)
            val answered = miss.choose(board, story.answer)
            assertEquals(level == Difficulty.LITTLE, answered.solved)
            if (answered.solved) continue
            assertEquals(AdventurePlay(1), answered)
            val partial = answered.choose(board, sceneIds.first())
            assertEquals(partial, partial.choose(board, sceneIds.first()).check(board))
            assertEquals(answered, partial.undo())
            for (first in sceneIds) for (second in sceneIds - first) {
                val order = listOf(first, second) + ((sceneIds - first) - second)
                val placed = order.fold(answered) { p, id -> p.choose(board, id) }
                assertEquals(order == sceneIds, placed.solved)
                assertFalse(placed.wrong)
                val result = placed.check(board)
                assertEquals(order == sceneIds, result.solved)
                assertEquals(order != sceneIds, result.wrong)
                assertEquals(order, result.picks)
            }
        }
    }

    @Test fun serveRequiresExactlyTheMultisetIncludingBothLinesAndPreservesTheBasketOnAMiss() {
        for (level in Game.LANG_SHOP.levels) for (round in bank.copy(activity = Adventure.SHOP).deal(level, 4)) {
            val board = round as ShopBoard
            val wanted = board.requests.flatMap { line -> List(line.count) { line.item } }
            val initial = AdventurePlay()
            assertFalse(initial.canCheck(board))
            val ready = wanted.reversed().fold(initial) { state, item -> state.choose(board, item) }
            assertFalse(ready.solved)
            assertTrue(ready.check(board).solved)
            assertFalse(ready.undo().check(board).solved)
            for (extra in board.choices) {
                val miss = ready.choose(board, extra).check(board)
                assertTrue(miss.wrong && !miss.solved)
                assertEquals(ready.picks + extra, miss.picks)
                assertTrue(miss.undo().check(board).solved)
                assertEquals(initial, miss.undo(clear = true))
            }
        }
    }
}
