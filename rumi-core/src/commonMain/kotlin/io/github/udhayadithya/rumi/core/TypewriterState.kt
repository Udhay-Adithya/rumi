package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Reveals appended text at a steady character rate.
 *
 * The state is clock-agnostic: call [advance] with elapsed milliseconds from a frame loop, a test clock, or a
 * coroutine delay. Reads of [visibleText] recompose when characters are revealed.
 */
@Stable
public class TypewriterState(
    charsPerSecond: Float = 90f,
) {
    init {
        require(charsPerSecond > 0f) { "charsPerSecond must be positive" }
    }

    public val charsPerSecond: Float = charsPerSecond

    private var target by mutableStateOf("")
    private var revealed by mutableStateOf(0)
    private var fractionalCharacters: Float = 0f

    /** Everything appended so far. */
    public val targetText: String
        get() = target

    /** Number of characters currently revealed. */
    public val visibleCharacterCount: Int
        get() = revealed.coerceAtMost(target.length)

    /** The currently revealed prefix of [targetText]. */
    public val visibleText: String
        get() = target.take(visibleCharacterCount)

    /** True while characters remain to be revealed. */
    public val isRevealing: Boolean
        get() = visibleCharacterCount < target.length

    /** Append more text to the reveal queue. */
    public fun append(text: String) {
        if (text.isNotEmpty()) target += text
    }

    /**
     * Advance the reveal clock by [deltaMillis].
     *
     * @return true when the visible text changed.
     */
    public fun advance(deltaMillis: Long): Boolean {
        var changed = false
        if (deltaMillis > 0L && isRevealing) {
            fractionalCharacters += deltaMillis * charsPerSecond / MILLIS_PER_SECOND
            val wholeCharacters = fractionalCharacters.toInt()
            if (wholeCharacters > 0) {
                fractionalCharacters -= wholeCharacters
                val next = (revealed + wholeCharacters).coerceAtMost(target.length)
                changed = next != revealed
                if (changed) {
                    revealed = next
                    if (!isRevealing) fractionalCharacters = 0f
                }
            }
        }
        return changed
    }

    /** Reveal every queued character immediately, for example when motion is disabled. */
    public fun revealAll() {
        revealed = target.length
        fractionalCharacters = 0f
    }

    /** Discard queued and revealed text. */
    public fun reset() {
        target = ""
        revealed = 0
        fractionalCharacters = 0f
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1000f
    }
}

/** Remember a [TypewriterState] keyed by its reveal rate. */
@Composable
public fun rememberTypewriterState(charsPerSecond: Float = 90f): TypewriterState =
    remember(charsPerSecond) { TypewriterState(charsPerSecond = charsPerSecond) }
