package com.korv.sidequest

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SidequestUiTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun waitForHome(){
        rule.waitUntil(timeoutMillis=15000){rule.onAllNodesWithTag("tab-CATEGORIES").fetchSemanticsNodes().isNotEmpty()}
    }
    @Test fun openQuestBoardAndGenerate(){
        waitForHome()
        rule.onNodeWithTag("tab-CATEGORIES").performClick()
        rule.onNodeWithText("Open quest board").performScrollTo().performClick()
        rule.onNodeWithText("Generate quest board").performScrollTo().performClick()
        rule.waitUntil(timeoutMillis=15000){rule.onAllNodesWithText("Preview mission").fetchSemanticsNodes().isNotEmpty()}
        rule.onAllNodesWithText("Preview mission")[0].performScrollTo().performClick()
        rule.waitUntil(timeoutMillis=15000){rule.onAllNodesWithText("Accept quest").fetchSemanticsNodes().isNotEmpty()}
        rule.onNodeWithText("Accept quest").assertExists()
    }
    @Test fun profileAndLibraryNavigation(){
        waitForHome()
        rule.onNodeWithTag("tab-PROFILE").performClick()
        rule.onNodeWithText("Android integrations").assertExists()
        rule.onNodeWithTag("tab-HISTORY").performClick()
        rule.onNodeWithText("Your library").assertExists()
    }
}
