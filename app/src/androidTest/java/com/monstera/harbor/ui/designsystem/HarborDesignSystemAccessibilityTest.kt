package com.monstera.harbor.ui.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HarborDesignSystemAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun quickActionUsesVisibleTextWithoutDuplicateIconDescription() {
        composeRule.setContent {
            MaterialTheme {
                HarborQuickActionTile(
                    label = "Send files",
                    icon = HarborIconKind.Send,
                    onClick = {},
                )
            }
        }

        composeRule
            .onAllNodesWithContentDescription("Send files", useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onNodeWithText("Send files").assertExists().assertHasClickAction()
    }

    @Test
    fun privacyFactUsesVisibleTextWithoutDuplicateIconDescription() {
        composeRule.setContent {
            MaterialTheme {
                HarborPrivacyPanel(
                    facts = listOf(
                        PrivacyFact(
                            title = "No analytics",
                            body = "Harbor does not collect usage data.",
                            icon = HarborIconKind.Analytics,
                        ),
                    ),
                )
            }
        }

        composeRule
            .onAllNodesWithContentDescription("No analytics", useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onNodeWithText("No analytics").assertExists()
    }

    @Test
    fun bottomNavigationKeepsTargetsAboveSystemNavigationAndReservesSpaceInScaffold() {
        val noInsets = WindowInsets(0, 0, 0, 0)
        var navigationInsets by mutableStateOf(noInsets)
        var settingsOpened = false
        composeRule.setContent {
            MaterialTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = noInsets,
                    bottomBar = {
                        HarborBottomBar(
                            active = HarborIconKind.Home,
                            onSettings = { settingsOpened = true },
                            modifier = Modifier.testTag("bottom-bar"),
                            windowInsets = navigationInsets,
                        )
                    },
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        Box(Modifier.fillMaxSize().testTag("scaffold-content"))
                    }
                }
            }
        }

        val bar = composeRule.onNodeWithTag("bottom-bar")
        val settings = composeRule.onNodeWithText("Settings")
        val before = settings.getUnclippedBoundsInRoot()
        composeRule.runOnIdle {
            navigationInsets = WindowInsets(left = 24.dp, top = 0.dp, right = 32.dp, bottom = 48.dp)
        }

        val surface = bar.getUnclippedBoundsInRoot()
        val after = settings.getUnclippedBoundsInRoot()
        val first = composeRule.onNodeWithText("Personal").getUnclippedBoundsInRoot()
        val content = composeRule.onNodeWithTag("scaffold-content").getUnclippedBoundsInRoot()
        assertEquals(48f, (before.bottom - after.bottom).value, 1f)
        assertTrue(after.right <= surface.right - 32.dp)
        assertTrue(first.left >= surface.left + 24.dp)
        assertEquals(surface.top.value, content.bottom.value, 1f)
        settings.performClick()
        composeRule.runOnIdle { assertTrue(settingsOpened) }
    }

    @Test
    fun bottomNavigationUsesVisibleTextWithoutDuplicateIconDescription() {
        composeRule.setContent {
            MaterialTheme {
                HarborBottomBar(
                    active = HarborIconKind.Home,
                    onPersonal = {},
                )
            }
        }

        composeRule
            .onAllNodesWithContentDescription("Personal", useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onNodeWithText("Personal").assertExists().assertHasClickAction()
    }
}
