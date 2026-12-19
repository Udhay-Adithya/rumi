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
            val models = listOf(atlasModel, novaModel)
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

            runOnIdle { selectedId = atlasModel.id }
            waitForIdle()

            onNodeWithContentDescription("Model: Atlas Pro").assertIsDisplayed()
            onNodeWithText("Atlas Pro").assertIsDisplayed()
            onNodeWithText("Rumi Labs").assertIsDisplayed()
        }

    @Test
    fun openingSheetSelectsModelInvokesCallbackAndCloses() =
        runComposeUiTest {
            val models = listOf(atlasModel, novaModel)
            var selectedId by mutableStateOf(atlasModel.id)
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

            onNodeWithContentDescription("Model: Atlas Pro").performClick()
            waitForIdle()

            onNodeWithText("Choose a model").assertIsDisplayed()
            onNode(isSelected().and(hasText("Atlas Pro"))).assertIsDisplayed()
            onNodeWithText("Fast general model").assertIsDisplayed()
            onNodeWithText("Tools").assertIsDisplayed()
            onNodeWithText("128k context").assertIsDisplayed()
            onNodeWithText("Default").assertIsDisplayed()
            onNodeWithText("Nova Mini").assertIsDisplayed()
            onNodeWithText("Northstar").assertIsDisplayed()
            onNodeWithText("200k context").assertIsDisplayed()

            onNodeWithText("Nova Mini").performClick()
            waitForIdle()

            assertEquals(novaModel, selectedModel)
            assertEquals(novaModel.id, selectedId)
            onNodeWithText("Choose a model").assertDoesNotExist()
            onNodeWithContentDescription("Model: Nova Mini").assertIsDisplayed()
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
                        models = listOf(atlasModel),
                        enabled = false,
                    )
                }
            }

            onNodeWithContentDescription("Select model").assertIsNotEnabled()
            onNodeWithText("Choose a model").assertDoesNotExist()
        }
}

private val atlasModel =
    ModelOption(
        id = "atlas-pro",
        name = "Atlas Pro",
        provider = "Rumi Labs",
        description = "Fast general model",
        contextWindowTokens = 128000,
        capabilities = setOf(ModelCapability.Reasoning, ModelCapability.Tools, ModelCapability.Vision),
        badge = "Default",
    )

private val novaModel =
    ModelOption(
        id = "nova-mini",
        name = "Nova Mini",
        provider = "Northstar",
        description = "Long context writing model",
        contextWindowTokens = 200000,
        capabilities = setOf(ModelCapability.Reasoning, ModelCapability.Streaming),
    )
