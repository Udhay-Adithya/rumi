package io.github.udhayadithya.rumi.sample

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppTest {
    @Test
    fun showsBrandAndPrimaryDestinations() =
        runComposeUiTest {
            setContent { App() }

            onNodeWithText("Agentic UI toolkit").assertIsDisplayed()
            onNodeWithText("Workbench").assertIsDisplayed()
            onNodeWithText("Gallery").assertIsDisplayed()
            onNodeWithText("Workflow").assertIsDisplayed()
            onNodeWithText("Voice").assertIsDisplayed()
        }

    @Test
    fun navigatesToGalleryAndTogglesTheme() =
        runComposeUiTest {
            setContent { App() }

            onNodeWithText("Gallery").performClick()
            onNodeWithText("Component gallery").assertIsDisplayed()
            val startedOnDarkLabel = onAllNodesWithText("Dark mode").fetchSemanticsNodes().isNotEmpty()
            onNodeWithContentDescription("Toggle color theme").performClick()
            if (startedOnDarkLabel) {
                onNodeWithText("Light mode").assertIsDisplayed()
            } else {
                onNodeWithText("Dark mode").assertIsDisplayed()
            }
        }

    @Test
    fun navigatesToWorkflowAndVoice() =
        runComposeUiTest {
            setContent { App() }

            onNodeWithText("Workflow").performClick()
            onNodeWithText("Sprint execution").assertIsDisplayed()
            onNodeWithText("Voice").performClick()
            onNodeWithText("Rumi voice").assertIsDisplayed()
        }
}
