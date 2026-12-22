package com.doradsoft.ulpan.blessings

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BlessingsScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun open(level: Difficulty) {
        ui.libraryCard(Subcategory.MISHNA, Game.BLESSINGS).performClick()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-${level.name}").performClick()
    }

    private fun cards(prefix: String, count: Int) = ui.onAllNodes(SemanticsMatcher(prefix) {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }).assertCountEquals(count).fetchSemanticsNodes().map {
        it.config[SemanticsProperties.TestTag].removePrefix(prefix)
    }

    private fun blessing(food: String) = when (food) {
        "APPLE", "GRAPES", "POMEGRANATE", "ORANGE", "PEAR", "PLUM", "APRICOT" -> "TREE"
        "CUCUMBER", "TOMATO", "WATERMELON", "PEPPER", "STRAWBERRY" -> "GROUND"
        "BREAD" -> "HAMOTZI"
        "NOODLES" -> "MEZONOT"
        "JUICE" -> "GEFEN"
        "MILK", "EGG" -> "SHEHAKOL"
        else -> error("Unknown food $food")
    }

    @Test
    fun littleChildrenCanMatchProduceToTreeAndSoilWithoutReading() {
        open(Difficulty.LITTLE)
        val produce = mapOf("APPLE" to "תפוח", "GRAPES" to "ענבים", "POMEGRANATE" to "רימון", "ORANGE" to "תפוז",
            "PEAR" to "אגס", "PLUM" to "שזיף", "APRICOT" to "משמש", "STRAWBERRY" to "תות שדה",
            "CUCUMBER" to "מלפפון", "TOMATO" to "עגבנייה", "WATERMELON" to "אבטיח", "PEPPER" to "פלפל")
        val pictures = mapOf("TREE" to "עץ", "GROUND" to "אדמה")
        val foods = cards("food-", 2)
        assertEquals(pictures.keys, cards("blessing-", 2).toSet())
        assertEquals(pictures.keys, foods.map(::blessing).toSet())
        for ((tag, name) in foods.associate { "food-$it" to produce.getValue(it) } +
                pictures.mapKeys { "blessing-${it.key}" }) {
            // The number or letter badge is the only printed text before the child taps.
            val picture = ui.onNodeWithTag(tag).assertContentDescriptionEquals(name)
            val text = picture.fetchSemanticsNode().config[SemanticsProperties.Text]
            assertEquals(1, text.single().text.length)
        }
        for (food in foods) {
            val item = ui.onNodeWithTag("food-$food")
            val answer = ui.onNodeWithTag("blessing-${blessing(food)}")
            item.performTouchInput { click() }
            answer.performTouchInput { click() }
            item.assertTextContains("✓")
            answer.assertTextContains("✓")
        }
        ui.onNodeWithText("ללוח הבא").performClick()
        ui.onNodeWithText("✓").assertDoesNotExist()
    }

    @Test
    fun teensCanSolveAllSixBlessingsOnOneShuffledBoard() {
        open(Difficulty.TEEN)
        val expected = setOf("TREE", "GROUND", "HAMOTZI", "MEZONOT", "GEFEN", "SHEHAKOL")
        val foods = cards("food-", 6)
        assertEquals(expected, cards("blessing-", 6).toSet())
        assertEquals(expected, foods.map(::blessing).toSet())
        for (food in foods) {
            val item = ui.onNodeWithTag("food-$food")
            val answer = ui.onNodeWithTag("blessing-${blessing(food)}")
            answer.performClick()
            item.performClick()
            item.assertTextContains("✓")
            answer.assertTextContains("✓")
        }
        ui.onNodeWithText("ללוח הבא").assertIsEnabled()
    }

    @Test
    fun bothSidesExposeHoldPreviewAtLittleAndDoNotSubmitOnHold() {
        open(Difficulty.LITTLE)
        val preview = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
        val foods = cards("food-", 2)
        val firstFood = foods.first()
        val wrongBlessing = if (blessing(firstFood) == "TREE") "GROUND" else "TREE"
        val foodNode = ui.onNodeWithTag("food-$firstFood").assert(preview)
        val wrongNode = ui.onNodeWithTag("blessing-$wrongBlessing").assert(preview)
        foodNode.performTouchInput { click() }
        foodNode.assertIsSelected()
        wrongNode.performTouchInput { longClick() }
        foodNode.assertIsSelected()
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        ui.onNodeWithText("✓").assertDoesNotExist()
    }
}
