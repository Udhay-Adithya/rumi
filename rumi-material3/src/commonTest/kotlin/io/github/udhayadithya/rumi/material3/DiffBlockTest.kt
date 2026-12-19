package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DiffBlockTest {
    @Test
    fun rendersHeaderAddDeleteCountsAndRows() =
        runComposeUiTest {
            val lines =
                listOf(
                    DiffLine(DiffLineKind.Hunk, "@@ -1,2 +1,3 @@"),
                    DiffLine(DiffLineKind.Context, "fun main() {", oldLineNumber = 1, newLineNumber = 1),
                    DiffLine(DiffLineKind.Deletion, "  oldCall()", oldLineNumber = 2),
                    DiffLine(DiffLineKind.Addition, "  newCall()", newLineNumber = 2),
                    DiffLine(DiffLineKind.Addition, "  extra()", newLineNumber = 3),
                )
            setContent {
                RumiTheme {
                    DiffBlock(lines = lines, filePath = "src/App.kt")
                }
            }

            onNodeWithText("src/App.kt").assertIsDisplayed()
            onNodeWithText("+2").assertIsDisplayed()
            onNodeWithText("-1").assertIsDisplayed()
            onNodeWithText("@@ -1,2 +1,3 @@").assertIsDisplayed()
            onNodeWithText("fun main() {").assertIsDisplayed()
            onNodeWithText("  oldCall()").assertIsDisplayed()
            onNodeWithText("  newCall()").assertIsDisplayed()
            onNodeWithText("  extra()").assertIsDisplayed()
        }

    @Test
    fun usesTitleOrChangesFallbackAndFilePathPrecedence() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    DiffBlock(lines = listOf(DiffLine(DiffLineKind.Context, "same")))
                }
            }

            onNodeWithText("Changes").assertIsDisplayed()
        }

    @Test
    fun titleIsUsedWhenFilePathIsAbsent() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    DiffBlock(
                        lines = listOf(DiffLine(DiffLineKind.Context, "same")),
                        title = "Patch",
                    )
                }
            }

            onNodeWithText("Patch").assertIsDisplayed()
            onNodeWithText("Changes").assertDoesNotExist()
        }

    @Test
    fun copyButtonBuildsPlainDiffText() =
        runComposeUiTest {
            val lines =
                listOf(
                    DiffLine(DiffLineKind.Hunk, "@@ -1,2 +1,3 @@"),
                    DiffLine(DiffLineKind.Context, "keep", oldLineNumber = 1, newLineNumber = 1),
                    DiffLine(DiffLineKind.Deletion, "old()", oldLineNumber = 2),
                    DiffLine(DiffLineKind.Addition, "new()", newLineNumber = 2),
                )
            var copied: String? = null
            setContent {
                RumiTheme {
                    DiffBlock(lines = lines, onCopy = { copied = it })
                }
            }

            onNodeWithText("+1").assertIsDisplayed()
            onNodeWithText("-1").assertIsDisplayed()
            onNodeWithContentDescription("Copy diff")
                .assertIsDisplayed()
                .performClick()
            val expected =
                """
                @@ -1,2 +1,3 @@
                 keep
                -old()
                +new()
                """.trimIndent()
            runOnIdle { assertEquals(expected, copied) }
        }

    @Test
    fun copyAddsHunkPrefixWhenMarkerIsMissing() =
        runComposeUiTest {
            var copied: String? = null
            setContent {
                RumiTheme {
                    DiffBlock(
                        lines = listOf(DiffLine(DiffLineKind.Hunk, "Section")),
                        onCopy = { copied = it },
                    )
                }
            }

            onNodeWithContentDescription("Copy diff").performClick()
            runOnIdle { assertEquals("@@ Section", copied) }
        }

    @Test
    fun copyButtonIsHiddenWithoutCallback() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    DiffBlock(lines = listOf(DiffLine(DiffLineKind.Context, "same")))
                }
            }

            onNodeWithContentDescription("Copy diff").assertDoesNotExist()
        }

    @Test
    fun emptyDiffShowsNoChanges() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    DiffBlock(lines = emptyList(), onCopy = {})
                }
            }

            onNodeWithText("No changes").assertIsDisplayed()
            onNodeWithText("+0").assertIsDisplayed()
            onNodeWithText("-0").assertIsDisplayed()
            onNodeWithContentDescription("Copy diff").assertIsDisplayed()
        }
}
