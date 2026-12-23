package com.doradsoft.ulpan

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class PrivacyPolicyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun readOfflinePolicyAndReturnToCredits() {
        ui.onNodeWithText("מדיניות פרטיות ותנאי שימוש").performScrollTo().performClick()
        ui.onNodeWithText("אולפן (Ulpan) מבית DoradSoft", substring = true).assertIsDisplayed()
        ui.onNodeWithText("התקדמות ואיפוס")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("מטרה חינוכית והסתייגות אחריות")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("פסיקה הלכתית מחייבת", substring = true)
            .performScrollTo().assertIsDisplayed()

        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("doradsoft@gmail.com").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithText("מקורות וקריינות").performScrollTo().performClick()
        ui.onNodeWithText("מודל הקול נועה", substring = true).assertExists()
        ui.onNodeWithText("doradsoft@gmail.com").assertDoesNotExist()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithText("מדיניות פרטיות ותנאי שימוש").assertHasClickAction()
    }
}
