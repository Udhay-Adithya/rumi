package io.github.udhayadithya.rumi.core

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Scroll and follow state for a streaming message list.
 *
 * The owner reports item count changes, content growth, and user-driven scroll changes. While [isPinnedToBottom] is
 * true, new content should keep the list anchored to the latest item. Once the user scrolls away, new content marks
 * [hasUnreadContent] so the UI can surface a jump-to-latest control.
 */
@Stable
public class MessageListState(
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
) {
    /** Underlying list state passed to the lazy list. */
    public val listState: LazyListState =
        LazyListState(
            firstVisibleItemIndex = initialFirstVisibleItemIndex.coerceAtLeast(0),
            firstVisibleItemScrollOffset = initialFirstVisibleItemScrollOffset.coerceAtLeast(0),
        )

    /** True while the viewport should follow the newest content. */
    public var isPinnedToBottom: Boolean by mutableStateOf(true)
        private set

    /** True when content arrived while the user was reading older items. */
    public var hasUnreadContent: Boolean by mutableStateOf(false)
        private set

    /** Number of items currently in the list. */
    public var itemCount: Int by mutableIntStateOf(0)
        private set

    /** Report a new total item count. Growth while scrolled away marks unread content. */
    public fun onItemCountChanged(count: Int) {
        val safeCount = count.coerceAtLeast(0)
        if (safeCount > itemCount && !isPinnedToBottom) {
            hasUnreadContent = true
        }
        itemCount = safeCount
    }

    /** Report that the content of an existing item grew, such as streaming tokens in the last message. */
    public fun onContentGrew() {
        if (!isPinnedToBottom) hasUnreadContent = true
    }

    /**
     * Update follow mode from a user-driven scroll.
     *
     * @param canScrollForward true when older content is above and the viewport is not at the newest item.
     */
    public fun onUserScrolled(canScrollForward: Boolean) {
        isPinnedToBottom = !canScrollForward
        if (isPinnedToBottom) hasUnreadContent = false
    }

    /** Mark the viewport as anchored to the newest content and clear unread state. */
    public fun markPinnedToBottom() {
        isPinnedToBottom = true
        hasUnreadContent = false
    }

    /** Scroll to the newest item and resume following. Does nothing when the list is empty. */
    public suspend fun scrollToBottom(animated: Boolean = true) {
        val target = itemCount - 1
        if (target < 0) {
            markPinnedToBottom()
            return
        }
        if (animated) {
            listState.animateScrollToItem(target)
        } else {
            listState.scrollToItem(target)
        }
        markPinnedToBottom()
    }

    /** Launch [scrollToBottom] from a composition-scoped [scope]. */
    public fun requestScrollToBottom(
        scope: CoroutineScope,
        animated: Boolean = true,
    ) {
        scope.launch { scrollToBottom(animated = animated) }
    }
}

/** Remember a [MessageListState] for the lifetime of a composition. */
@Composable
public fun rememberMessageListState(
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
): MessageListState =
    remember(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset) {
        MessageListState(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset)
    }
