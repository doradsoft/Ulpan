package com.doradsoft.ulpan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.blessings.BlessingsScreen
import com.doradsoft.ulpan.refuge.RefugeCity
import com.doradsoft.ulpan.refuge.refugeRounds
import com.doradsoft.ulpan.sanctity.campRounds
import com.doradsoft.ulpan.sanctity.camps
import com.doradsoft.ulpan.sanctity.degrees
import com.doradsoft.ulpan.sanctity.sanctityRounds
import com.doradsoft.ulpan.sanctity.tribeRounds
import com.doradsoft.ulpan.temple.CourtGate
import com.doradsoft.ulpan.temple.TempleScreen
import com.doradsoft.ulpan.tour.TourScreen
import org.junit.Rule
import org.junit.Test

class StudyScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun open(vararg citations: String) {
        ui.onNodeWithTag("study").assert(hasAnyAncestor(hasTestTag("game-toolbar")))
            .assertTextContains("לימוד").performClick()
        ui.onNodeWithTag("study-unit").assertIsDisplayed()
        for (citation in citations) {
            ui.onNodeWithTag("study-source").assert(hasAnyDescendant(hasText(citation)))
        }
    }

    private fun label(text: String) {
        ui.onNode(hasText(text) and hasAnyAncestor(hasTestTag("study-diagram"))).assertExists()
    }

    private fun close() {
        ui.onNodeWithTag("study-close").assertIsDisplayed().performClick()
        ui.onNodeWithTag("study-unit").assertDoesNotExist()
    }

    @Test fun allTenDegreesWithoutDisturbingTheVirtualTour() {
        ui.setContent { ChallengeRounds(Game.SANCTITY, {}, Difficulty.LITTLE, ::sanctityRounds) }
        ui.onNodeWithText("הר הבית").performClick()
        ui.onNodeWithTag("step-4").performClick()
        open("רמב״ם, הלכות בית הבחירה ז׳, י״ג", "רמב״ם, הלכות בית הבחירה ז׳, י״ד")
        degrees.forEach { label(it.text) }
        close()
        ui.onNodeWithTag("step-4").assertIsSelected()
        ui.onNodeWithTag("step-2").performClick()
        ui.onNodeWithText("✓  הר הבית").assertExists()
    }

    @Test fun allThreeCampsWithTheirDesertAndTempleBoundaries() {
        ui.setContent { ChallengeRounds(Game.CAMPS, {}, Difficulty.LITTLE, ::campRounds) }
        open("רמב״ם, הלכות בית הבחירה ז׳, י״א")
        camps.forEach { label(it.text) }
        ui.onNodeWithTag("study-diagram").assert(hasAnyDescendant(
            hasText("מפתח חצר המשכן", substring = true) and hasText("מפתח העזרה", substring = true)))
        close()
    }

    @Test fun bothBanksAndBothVersesFromTheFirstThreeCityStage() {
        ui.setContent { ChallengeRounds(Game.REFUGE, {}, Difficulty.LITTLE, ::refugeRounds) }
        open("יהושע כ׳, ז׳", "יהושע כ׳, ח׳")
        RefugeCity.entries.forEach { label(it.city.text) }
        close()
        ui.onNodeWithTag("refuge-count").assertTextEquals("0 מתוך 3")
    }

    @Test fun bothMishnayotAllThirteenGatesAndAliasesWithoutChangingTheStep() {
        ui.setContent { TempleScreen({}) }
        ui.onNodeWithTag("step-8").performClick()
        open("משנה מידות א׳, ד׳", "משנה מידות ב׳, ו׳")
        CourtGate.entries.forEach { gate ->
            label(gate.label)
            gate.alias?.let { label(it.text) }
        }
        close()
        ui.onNodeWithTag("step-8").assertIsSelected()
    }

    @Test fun matchingScreenOpensCardStudyUnitWithoutLosingBoard() {
        ui.setContent { BlessingsScreen({}, Difficulty.LITTLE) }
        open("משנה ברכות ו׳, א׳–ג׳")
        label("המוציא לחם מן הארץ")
        label("בורא מיני מזונות")
        close()
        ui.onNodeWithTag("study").assertIsDisplayed()
    }

    @Test fun tourScreenOpensCardStudyUnitWithoutChangingTheStep() {
        ui.setContent { TourScreen({}, Difficulty.BIG) }
        ui.onNodeWithTag("step-4").performClick()
        open("תהלים מ״ח, י״ג")
        label("בצד מערב")
        close()
        ui.onNodeWithTag("step-4").assertIsSelected()
    }

    @Test fun challengeScreenOpensCardStudyUnit() {
        ui.setContent { ChallengeRounds(Game.TRIBES, {}, Difficulty.BIG, ::tribeRounds) }
        open("במדבר ב׳, ב׳")
        label("דגל מחנה יהודה")
        label("דגל מחנה ראובן")
        close()
        ui.onNodeWithTag("study").assertIsDisplayed()
    }

    @Test fun everyUnitDrawsItsCards() {
        var game by mutableStateOf(Game.entries.first())
        ui.setContent { StudyUnit(game) {} }
        for (next in Game.entries) {
            game = next
            ui.waitForIdle()
            ui.onNodeWithTag("study-unit").assertIsDisplayed()
        }
    }
}
