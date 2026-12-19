package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ClarificationAnswer
import io.github.udhayadithya.rumi.core.ClarificationOption
import io.github.udhayadithya.rumi.core.ClarificationRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ClarificationCardTest {
    @Test
    fun singleSelectReplacesSelectionAndSubmitsOptionId() =
        runComposeUiTest {
            val request =
                ClarificationRequest(
                    id = "q-1",
                    question = "Which environment should I deploy to?",
                    context = "The release candidate passed staging checks.",
                    options =
                        listOf(
                            ClarificationOption(
                                id = "staging",
                                label = "Staging",
                                description = "Shared test environment",
                            ),
                            ClarificationOption(
                                id = "prod",
                                label = "Production",
                                description = "Live customer traffic",
                            ),
                        ),
                    allowMultiple = false,
                    allowFreeText = false,
                )
            var submittedAnswer: ClarificationAnswer? = null
            var submittedRequest: ClarificationRequest? = null
            setContent {
                RumiTheme {
                    ClarificationCard(
                        request = request,
                        onSubmit = { answer, resolvedRequest ->
                            submittedAnswer = answer
                            submittedRequest = resolvedRequest
                        },
                    )
                }
            }

            onNodeWithText("Which environment should I deploy to?").assertIsDisplayed()
            onNodeWithText("The release candidate passed staging checks.").assertIsDisplayed()
            onNodeWithText("Submit answer").assertIsNotEnabled()
            onNode(hasSetTextAction()).assertDoesNotExist()

            onNodeWithText("Staging").assertIsNotSelected().performClick()
            waitForIdle()
            onNodeWithText("Staging")
                .assertIsSelected()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            onNodeWithText("Production").performClick()
            waitForIdle()
            onNodeWithText("Production").assertIsSelected()
            onNodeWithText("Staging").assertIsNotSelected()

            onNodeWithText("Submit answer").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(ClarificationAnswer(selectedOptionIds = setOf("prod"), text = null), submittedAnswer)
            assertEquals(request, submittedRequest)
        }

    @Test
    fun multiSelectAllowsTwoOptionsAndCombinesFreeText() =
        runComposeUiTest {
            val request =
                ClarificationRequest(
                    id = "q-2",
                    question = "Which checks should run?",
                    options =
                        listOf(
                            ClarificationOption(id = "lint", label = "Lint"),
                            ClarificationOption(id = "tests", label = "Tests"),
                            ClarificationOption(id = "build", label = "Build"),
                        ),
                    allowMultiple = true,
                    allowFreeText = true,
                )
            var submittedAnswer: ClarificationAnswer? = null
            setContent {
                RumiTheme {
                    ClarificationCard(
                        request = request,
                        onSubmit = { answer, _ -> submittedAnswer = answer },
                    )
                }
            }

            onNodeWithText("Lint").performClick()
            onNodeWithText("Build").performClick()
            waitForIdle()
            onNodeWithText("Lint")
                .assertIsSelected()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            onNodeWithText("Build").assertIsSelected()
            onNodeWithText("Tests").assertIsNotSelected()

            onNodeWithContentDescription("Answer").performTextInput("  Full suite  ")
            waitForIdle()
            onNodeWithText("Submit answer").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(
                ClarificationAnswer(selectedOptionIds = setOf("lint", "build"), text = "Full suite"),
                submittedAnswer,
            )
        }

    @Test
    fun blankFreeTextKeepsSubmitDisabledUntilTextIsNonBlank() =
        runComposeUiTest {
            val request =
                ClarificationRequest(
                    id = "q-3",
                    question = "Anything else I should know?",
                    allowFreeText = true,
                )
            var submitted = false
            setContent {
                RumiTheme {
                    ClarificationCard(
                        request = request,
                        onSubmit = { _, _ -> submitted = true },
                    )
                }
            }

            onNodeWithText("Submit answer").assertIsNotEnabled()
            onNodeWithContentDescription("Answer").performTextInput("   ")
            waitForIdle()
            onNodeWithText("Submit answer").assertIsNotEnabled()

            onNodeWithContentDescription("Answer").performTextReplacement("Add a summary")
            waitForIdle()
            onNodeWithText("Submit answer").assertIsEnabled().performClick()
            waitForIdle()

            assertTrue(submitted)
        }

    @Test
    fun resolvedAnswerShowsAnsweredStateAndDisablesControls() =
        runComposeUiTest {
            val answer =
                ClarificationAnswer(
                    selectedOptionIds = setOf("staging"),
                    text = "Deploy after review",
                )
            val request =
                ClarificationRequest(
                    id = "q-4",
                    question = "Which environment should I deploy to?",
                    options =
                        listOf(
                            ClarificationOption(id = "staging", label = "Staging"),
                            ClarificationOption(id = "prod", label = "Production"),
                        ),
                    allowFreeText = true,
                    answer = answer,
                )
            var submitted = 0
            setContent {
                RumiTheme {
                    ClarificationCard(
                        request = request,
                        onSubmit = { _, _ -> submitted += 1 },
                    )
                }
            }

            onNodeWithText("Answered").assertIsDisplayed()
            onNodeWithText("Staging").assertIsSelected().assertIsNotEnabled()
            onNodeWithText("Production").assertIsNotSelected().assertIsNotEnabled()
            onNodeWithContentDescription("Answer")
                .assertIsNotEnabled()
                .assert(hasText("Deploy after review"))
            onNodeWithText("Submit answer").assertIsNotEnabled()
            assertEquals(0, submitted)
        }
}
