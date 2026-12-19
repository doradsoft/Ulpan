package com.doradsoft.ulpan.perception

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class RolesRoundTest {
    @Test
    fun shuffledBoardsDealEveryClueAndNeverRepeatItOnTheNextBoard() {
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN), Game.ROLES.levels)
        assertThrows(IllegalArgumentException::class.java) { rolesRounds(Difficulty.BABY, Random(0)) }
        for ((level, size) in listOf(Difficulty.LITTLE to 3, Difficulty.BIG to 4, Difficulty.TEEN to 6)) {
            val deals = (0..20).map { seed ->
                val rounds = rolesRounds(level, Random(seed))
                assertEquals(5, rounds.size)
                assertEquals(RoleClue.entries.toSet(), rounds.flatMap { it.pieces }.toSet())
                assertEquals(5, rounds.map { it.pieces.toSet() }.distinct().size)
                assertTrue(rounds.zipWithNext().all { (a, b) -> a.pieces.intersect(b.pieces.toSet()).isEmpty() })
                for (round in rounds) {
                    assertEquals(size, round.total)
                    assertEquals(size, round.pieces.distinct().size)
                    assertEquals(RoleGroup.entries.toSet(), round.targets.toSet())
                    assertEquals(round.pieces.map { it.spoken }.toSet(), round.readings.toSet())
                    assertTrue(round.source.isNotBlank())
                    if (round.pieces.any { it.aliyah != null }) assertTrue(round.source.contains("העליות הרגיל"))
                    if (RoleClue.FATHER in round.pieces) assertTrue(round.source.contains("לאם בת ישראל"))
                }
                rounds.map { it.pieces to it.targets }
            }
            assertEquals(deals.first(), rolesRounds(level, Random(0)).map { it.pieces to it.targets })
            assertTrue(deals.map { it.first().first.toSet() }.distinct().size > 1)
            assertTrue(deals.map { it.first().second }.distinct().size > 1)
        }
    }

    @Test
    fun eachCardHasOneCorrectRoleAndBothRedemptionsNameTheResponsiblePerson() {
        val expected = mapOf(
            RoleGroup.KOHEN to setOf(RoleClue.FIRST, RoleClue.BLESSING, RoleClue.ALTAR,
                RoleClue.INCENSE, RoleClue.TRUMPETS),
            RoleGroup.LEVI to setOf(RoleClue.SECOND, RoleClue.SONG, RoleClue.GATES,
                RoleClue.CARRIER, RoleClue.TITHE),
            RoleGroup.YISRAEL to setOf(RoleClue.THIRD, RoleClue.FIELD, RoleClue.KING,
                RoleClue.FATHER, RoleClue.OWNER),
        )
        assertEquals("האב", RoleClue.FATHER.emphasis)
        assertEquals("בעל האתון", RoleClue.OWNER.emphasis)
        assertTrue(RoleClue.KING.spoken.text.contains("דוד המלך משבט יהודה"))
        assertTrue(RoleClue.CARRIER.spoken.text.contains("במדבר"))
        assertTrue(RoleClue.FIELD.spoken.text.contains("בנחלת שבטו"))
        val aliyot = RoleClue.entries.filter { it.aliyah != null }.sortedBy { it.aliyah }
        assertEquals(RoleGroup.entries.toList(), aliyot.map { it.group })
        assertEquals(listOf("עלייה ראשונה לתורה", "עלייה שנייה לתורה", "עלייה שלישית לתורה"),
            aliyot.map { it.spoken.text })
        for (round in rolesRounds(Difficulty.TEEN, Random(15))) {
            var state = round.start
            for ((slot, clue) in round.pieces.withIndex()) {
                val correct = round.targets.indices.single { round.accepts(slot, it) }
                assertTrue(clue in expected.getValue(round.targets[correct]))
                assertTrue(clue.source.isNotBlank())
                assertEquals(clue.spoken.text, round.pieceName(clue))
                assertSame(clue.spoken, round.reading(clue))
                clue.emphasis?.let { assertTrue(clue.spoken.text.startsWith(it)) }
                assertSame(state, round.drop(state, slot, (correct + 1) % 3))
                state = round.drop(state, slot, correct)
                assertTrue(clue in round.contents(state, correct))
                assertSame(state, round.drop(state, slot, correct))
            }
            assertTrue(round.solved(state))
            for (i in round.targets.indices) assertEquals(2, round.contents(state, i).size)
        }
    }
}
