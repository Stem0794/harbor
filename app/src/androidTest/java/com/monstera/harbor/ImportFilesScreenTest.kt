package com.monstera.harbor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ImportFilesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun doneRemainsReachableAfterMaximumFileImport() {
        var closed = false
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.height(320.dp)) {
                    ImportFilesScreen(
                        state = ImportState.Success((1..50).map { "Work file ${it}.pdf" }),
                        onDone = { closed = true },
                        onOpenInstaller = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Done").performScrollTo().assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertTrue(closed) }
    }
}
