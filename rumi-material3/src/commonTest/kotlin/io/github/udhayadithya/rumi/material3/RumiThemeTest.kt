package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.LocalRumiContentColor
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RumiThemeTest {
    @Test
    fun inheritsEnclosingMaterialThemeValues() =
        runComposeUiTest {
            var inheritedPrimary = Color.Unspecified
            setContent {
                MaterialTheme(colorScheme = lightColorScheme(primary = Color.Red)) {
                    RumiTheme {
                        inheritedPrimary = MaterialTheme.colorScheme.primary
                    }
                }
            }

            runOnIdle {
                assertEquals(Color.Red, inheritedPrimary)
            }
        }

    @Test
    fun providesConfigOverridesToDescendants() =
        runComposeUiTest {
            var observed = RumiConfig()
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    observed = LocalRumiConfig.current
                }
            }

            runOnIdle {
                assertFalse(observed.animationsEnabled)
                assertFalse(observed.hapticsEnabled)
            }
        }

    @Test
    fun exposesHostContentColorToCorePrimitives() =
        runComposeUiTest {
            var observed = Color.Unspecified
            setContent {
                CompositionLocalProvider(LocalContentColor provides Color.Blue) {
                    RumiTheme {
                        observed = LocalRumiContentColor.current
                    }
                }
            }

            runOnIdle {
                assertEquals(Color.Blue, observed)
            }
        }

    @Test
    fun usesDefaultConfigWhenNoneIsProvided() =
        runComposeUiTest {
            var observed = RumiConfig(animationsEnabled = false, hapticsEnabled = false)
            setContent {
                RumiTheme {
                    observed = LocalRumiConfig.current
                }
            }

            runOnIdle {
                assertTrue(observed.animationsEnabled)
                assertTrue(observed.hapticsEnabled)
            }
        }

    @Test
    fun rendersThemedContentWithAccessibleSemantics() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "Rumi",
                            modifier =
                                Modifier
                                    .testTag("theme-smoke")
                                    .semantics { contentDescription = "Rumi theme smoke test" },
                        )
                    }
                }
            }

            onNodeWithTag("theme-smoke").assertIsDisplayed()
            onNodeWithContentDescription("Rumi theme smoke test").assertIsDisplayed()
        }
}
