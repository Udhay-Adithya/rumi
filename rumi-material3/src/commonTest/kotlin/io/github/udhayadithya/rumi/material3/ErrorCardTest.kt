package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ErrorCardTest {
    @Test
    fun rendersDefaultTitleMessageWithoutOptionalSections() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    ErrorCard(message = "Could not reach the service")
                }
            }

            onNodeWithText("Something went wrong").assertIsDisplayed().assert(isHeading())
            onNodeWithText("Could not reach the service").assertIsDisplayed()
            onNodeWithText("Show details").assertDoesNotExist()
            onNodeWithText("Try again").assertDoesNotExist()
            onNodeWithText("Dismiss").assertDoesNotExist()
        }

    @Test
    fun invokesRetryAndDismissCallbacks() =
        runComposeUiTest {
            var retries = 0
            var dismissals = 0
            setContent {
                RumiTheme {
                    ErrorCard(
                        message = "The request timed out",
                        title = "Request failed",
                        retryLabel = "Retry request",
                        onRetry = { retries += 1 },
                        onDismiss = { dismissals += 1 },
                    )
                }
            }

            onNodeWithText("Request failed").assertIsDisplayed()
            onNodeWithText("Retry request").performClick()
            onNodeWithText("Dismiss").performClick()
            waitForIdle()

            assertEquals(1, retries)
            assertEquals(1, dismissals)
        }

    @Test
    fun togglesDetailsVisibility() =
        runComposeUiTest {
            val details = "Timeout after 30 seconds at the gateway"
            setContent {
                RumiTheme {
                    ErrorCard(
                        message = "The request timed out",
                        details = details,
                    )
                }
            }

            onNodeWithText("Show details")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText(details).assertDoesNotExist()

            onNodeWithText("Show details").performClick()
            waitForIdle()

            onNodeWithText(details).assertIsDisplayed()
            onNodeWithText("Hide details")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onNodeWithText("Show details").assertDoesNotExist()

            onNodeWithText("Hide details").performClick()
            waitForIdle()

            onNodeWithText(details).assertDoesNotExist()
            onNodeWithText("Show details").assertIsDisplayed()
        }

    @Test
    fun blankDetailsHidesDetailsToggle() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    ErrorCard(
                        message = "The request timed out",
                        details = "   ",
                        onRetry = {},
                    )
                }
            }

            onNodeWithText("Show details").assertDoesNotExist()
            onNodeWithText("Try again").assertIsDisplayed()
            onNodeWithText("Dismiss").assertDoesNotExist()
        }
}
