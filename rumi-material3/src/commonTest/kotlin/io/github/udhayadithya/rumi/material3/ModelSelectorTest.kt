package io.github.udhayadithya.rumi.material3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ModelCapability
import io.github.udhayadithya.rumi.core.ModelOption
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ModelSelectorTest {
    @Test
    fun triggerShowsSelectedModelOrFallbackWhenSelectionIsMissing() =
        runComposeUiTest {
            val models = listOf(gptModel, claudeModel)
            var selectedId by mutableStateOf<String?>("missing-id")
            setContent {
                RumiTheme {
                    ModelSelector(
                        models = models,
                        selectedModelId = selectedId,
                    )
                }
            }

            onNodeWithContentDescription("Select model").assertIsDisplayed()
            onNodeWithText("Select model").assertIsDisplayed()

            runOnIdle { selectedId = gptModel.id }
            waitForIdle()

            onNodeWithContentDescription("Model: GPT-4o").assertIsDisplayed()
            onNodeWithText("GPT-4o").assertIsDisplayed()
            onNodeWithText("OpenAI").assertIsDisplayed()
        }

    @Test
    fun openingSheetSelectsModelInvokesCallbackAndCloses() =
        runComposeUiTest {
            val models = listOf(gptModel, claudeModel)
            var selectedId by mutableStateOf(gptModel.id)
            var selectedModel: ModelOption? = null
            setContent {
                RumiTheme {
                    ModelSelector(
                        models = models,
                        selectedModelId = selectedId,
                        onModelSelected = { model ->
                            selectedModel = model
                            selectedId = model.id
                        },
                    )
                }
            }

            onNodeWithContentDescription("Model: GPT-4o").performClick()
            waitForIdle()

            onNodeWithText("Choose a model").assertIsDisplayed()
            onNode(isSelected().and(hasText("GPT-4o"))).assertIsDisplayed()
            onNodeWithText("Fast general model").assertIsDisplayed()
            onNodeWithText("Tools").assertIsDisplayed()
            onNodeWithText("128k context").assertIsDisplayed()
            onNodeWithText("Default").assertIsDisplayed()
            onNodeWithText("Claude Sonnet").assertIsDisplayed()
            onNodeWithText("Anthropic").assertIsDisplayed()
            onNodeWithText("200k context").assertIsDisplayed()

            onNodeWithText("Claude Sonnet").performClick()
            waitForIdle()

            assertEquals(claudeModel, selectedModel)
            assertEquals(claudeModel.id, selectedId)
            onNodeWithText("Choose a model").assertDoesNotExist()
            onNodeWithContentDescription("Model: Claude Sonnet").assertIsDisplayed()
        }

    @Test
    fun emptyModelListShowsEmptyMessageInSheet() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    ModelSelector(models = emptyList())
                }
            }

            onNodeWithContentDescription("Select model").assertIsDisplayed().performClick()
            waitForIdle()

            onNodeWithText("Choose a model").assertIsDisplayed()
            onNodeWithText("No models available").assertIsDisplayed()
        }

    @Test
    fun disabledSelectorCannotBeOpened() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    ModelSelector(
                        models = listOf(gptModel),
                        enabled = false,
                    )
                }
            }

            onNodeWithContentDescription("Select model").assertIsNotEnabled()
            onNodeWithText("Choose a model").assertDoesNotExist()
        }
}

private val gptModel =
    ModelOption(
        id = "gpt-4o",
        name = "GPT-4o",
        provider = "OpenAI",
        description = "Fast general model",
        contextWindowTokens = 128000,
        capabilities = setOf(ModelCapability.Reasoning, ModelCapability.Tools, ModelCapability.Vision),
        badge = "Default",
    )

private val claudeModel =
    ModelOption(
        id = "claude-sonnet",
        name = "Claude Sonnet",
        provider = "Anthropic",
        description = "Long context writing model",
        contextWindowTokens = 200000,
        capabilities = setOf(ModelCapability.Reasoning, ModelCapability.Streaming),
    )
