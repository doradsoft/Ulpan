package com.doradsoft.ulpan.speech

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReadAlongLayoutTest {
    @get:Rule val ui = createComposeRule()

    @Test fun wrappingAStoryNeverMovesTheTableOrAnswerBelowIt() {
        val story = "דוד יצא לדרך מוקדם בבוקר והגיע לירושלים אחרי שעתיים. כמה זמן ארכה הנסיעה?"
        val selected = mutableStateOf<IntRange?>(null)
        ui.setContent {
            Column(Modifier.width(242.dp)) {
                ReadAlongText(readAlong(story, selected.value),
                    Modifier.fillMaxWidth().testTag("story").clickable {},
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp, lineHeight = 30.sp, textAlign = TextAlign.Center))
                Box(Modifier.size(80.dp, 42.dp).testTag("helper"))
            }
        }
        val text = ui.onNodeWithTag("story")
        val answer = ui.onNodeWithTag("helper")
        val bounds = text.fetchSemanticsNode().boundsInRoot
        val helper = answer.fetchSemanticsNode().boundsInRoot
        val words = Regex("\\S+").findAll(story).map { it.range }.toList()
        for (word in words + listOf(0..0, 4..5, null)) {
            ui.runOnIdle { selected.value = word }
            assertEquals(bounds, text.fetchSemanticsNode().boundsInRoot)
            assertEquals(helper, answer.fetchSemanticsNode().boundsInRoot)
            val label = text.fetchSemanticsNode().config[SemanticsProperties.Text].single()
            assertEquals(story, label.text)
            assertEquals(word, label.spanStyles.singleOrNull()?.let { it.start until it.end })
        }
    }
}
