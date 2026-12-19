package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.Artifact
import io.github.udhayadithya.rumi.core.ArtifactKind
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ArtifactCardTest {
    @Test
    fun rendersArtifactDetailsAndActions() =
        runComposeUiTest {
            val artifact =
                Artifact(
                    id = "report",
                    title = "Quarterly report",
                    subtitle = "PDF summary",
                    kind = ArtifactKind.Code,
                    description = "Generated chart data",
                    language = "kotlin",
                )
            setContent {
                RumiTheme {
                    ArtifactCard(
                        artifact = artifact,
                        actions = { Text(text = "Open artifact") },
                    )
                }
            }

            onNodeWithText("Code").assertIsDisplayed()
            onNodeWithText("kotlin").assertIsDisplayed()
            onNodeWithText("Quarterly report").assertIsDisplayed()
            onNodeWithText("PDF summary").assertIsDisplayed()
            onNodeWithText("Generated chart data").assertIsDisplayed()
            onNodeWithText("Open artifact").assertIsDisplayed()
            onNodeWithContentDescription("Artifact: Quarterly report").assertDoesNotExist()
        }

    @Test
    fun clickableCardInvokesCallback() =
        runComposeUiTest {
            val artifact =
                Artifact(
                    id = "dataset",
                    title = "Sales data",
                    kind = ArtifactKind.Data,
                )
            var clicked: Artifact? = null
            setContent {
                RumiTheme {
                    ArtifactCard(
                        artifact = artifact,
                        onClick = { clicked = it },
                    )
                }
            }

            onNodeWithText("Data").assertIsDisplayed()
            onNodeWithContentDescription("Artifact: Sales data")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            runOnIdle { assertEquals(artifact, clicked) }
        }
}
