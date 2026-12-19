package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BranchSwitcherTest {
    @Test
    fun rendersPositionLabelAsLiveRegionAndButtonLabels() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = 1, branchCount = 3)
                }
            }

            onNodeWithText("Branch 2 of 3")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            onNodeWithContentDescription("Branch 2 of 3").assertIsDisplayed()
            onNodeWithText("Previous").assertIsDisplayed()
            onNodeWithText("Next").assertIsDisplayed()
            onNodeWithContentDescription("Previous branch").assertIsEnabled()
            onNodeWithContentDescription("Next branch").assertIsEnabled()
        }

    @Test
    fun customLabelKeepsBranchPositionDescription() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = 0, branchCount = 4, label = "feature/login")
                }
            }

            onNodeWithText("feature/login").assertIsDisplayed()
            onNodeWithContentDescription("Branch 1 of 4").assertIsDisplayed()
            onNodeWithText("Branch 1 of 4").assertDoesNotExist()
        }

    @Test
    fun navigationButtonsInvokeCallbacks() =
        runComposeUiTest {
            var previousCount = 0
            var nextCount = 0
            setContent {
                RumiTheme {
                    BranchSwitcher(
                        branchIndex = 1,
                        branchCount = 3,
                        onPrevious = { previousCount += 1 },
                        onNext = { nextCount += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Previous branch").performClick()
            onNodeWithContentDescription("Next branch").performClick()
            runOnIdle {
                assertEquals(1, previousCount)
                assertEquals(1, nextCount)
            }
        }

    @Test
    fun previousDisabledAtFirstBranch() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = 0, branchCount = 3)
                }
            }

            onNodeWithContentDescription("Previous branch").assertIsNotEnabled()
            onNodeWithContentDescription("Next branch").assertIsEnabled()
        }

    @Test
    fun nextDisabledAtLastBranch() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = 2, branchCount = 3)
                }
            }

            onNodeWithContentDescription("Previous branch").assertIsEnabled()
            onNodeWithContentDescription("Next branch").assertIsNotEnabled()
        }

    @Test
    fun zeroBranchesShowsNoBranchesAndDisablesBothButtons() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = 0, branchCount = 0)
                }
            }

            onNodeWithText("No branches").assertIsDisplayed()
            onNodeWithContentDescription("No branches").assertIsDisplayed()
            onNodeWithContentDescription("Previous branch").assertIsNotEnabled()
            onNodeWithContentDescription("Next branch").assertIsNotEnabled()
        }

    @Test
    fun negativeIndexClampsLabelAndDisablesBothButtons() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = -3, branchCount = 3)
                }
            }

            onNodeWithContentDescription("Branch 1 of 3").assertIsDisplayed()
            onNodeWithContentDescription("Previous branch").assertIsNotEnabled()
            onNodeWithContentDescription("Next branch").assertIsNotEnabled()
        }

    @Test
    fun largeIndexClampsLabelAndDisablesBothButtons() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    BranchSwitcher(branchIndex = 99, branchCount = 3)
                }
            }

            onNodeWithContentDescription("Branch 3 of 3").assertIsDisplayed()
            onNodeWithContentDescription("Previous branch").assertIsNotEnabled()
            onNodeWithContentDescription("Next branch").assertIsNotEnabled()
        }
}
