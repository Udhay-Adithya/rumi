package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.MessageListState
import io.github.udhayadithya.rumi.core.rememberMessageListState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val CONVERSATION_DESCRIPTION = "Conversation"
private const val NEW_MESSAGES_LABEL = "New messages"
private const val JUMP_TO_LATEST_LABEL = "Jump to latest"
private const val MAX_FOLLOW_MEASURE_PASSES = 3
private val jumpButtonBottomPadding = 12.dp

/**
 * Scrolling message list with follow-latest behavior for streaming conversations.
 *
 * The list renders [content] in a [LazyColumn] backed by [state]'s list state. Every change in [itemCount] is
 * reported to [state], and every change in [contentVersion] marks content growth on the newest item. While
 * [MessageListState.isPinnedToBottom] is true the newest item stays in view, including when it grows taller than the
 * viewport. User scrolling updates the pinned state, and a button labeled "New messages" or "Jump to latest" appears
 * when the reader has scrolled away. When [itemCount] is zero, [emptyContent] is shown instead of the list.
 *
 * @param itemCount Number of items provided by [content].
 * @param state Follow and scroll state for the list.
 * @param modifier Modifier applied to the outer container.
 * @param contentVersion Optional value that changes whenever the newest item's content grows, such as a token
 *   counter or the latest text length.
 * @param isStreaming Whether content is currently streaming. Jump actions are instant while streaming.
 * @param contentPadding Padding passed to the lazy list.
 * @param verticalArrangement Arrangement passed to the lazy list.
 * @param emptyContent Slot shown when [itemCount] is zero.
 * @param content Lazy list items. It should contain [itemCount] items.
 */
@Composable
public fun MessageList(
    itemCount: Int,
    state: MessageListState = rememberMessageListState(),
    modifier: Modifier = Modifier,
    contentVersion: Any? = null,
    isStreaming: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    emptyContent: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val autoScroll = remember { mutableStateOf(false) }
    val scrollGeneration = remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val scope = rememberCoroutineScope()
    ObserveUserScroll(state = state, autoScroll = autoScroll)
    MessageListAutoFollow(
        state = state,
        itemCount = itemCount,
        contentVersion = contentVersion,
        autoScroll = autoScroll,
        scrollGeneration = scrollGeneration,
    )
    Box(modifier = modifier) {
        if (itemCount == 0) {
            Box(
                modifier = Modifier.fillMaxSize().semantics { contentDescription = CONVERSATION_DESCRIPTION },
                contentAlignment = Alignment.Center,
            ) {
                emptyContent()
            }
        } else {
            LazyColumn(
                state = state.listState,
                modifier = Modifier.fillMaxSize().semantics { contentDescription = CONVERSATION_DESCRIPTION },
                contentPadding = contentPadding,
                verticalArrangement = verticalArrangement,
                content = content,
            )
        }
        if (itemCount > 0 && !state.isPinnedToBottom) {
            JumpToLatestButton(
                hasUnreadContent = state.hasUnreadContent,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        jumpToLatest(
                            state = state,
                            itemCount = itemCount,
                            animated = animationsEnabled && !isStreaming,
                            autoScroll = autoScroll,
                            scrollGeneration = scrollGeneration,
                        )
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun MessageListAutoFollow(
    state: MessageListState,
    itemCount: Int,
    contentVersion: Any?,
    autoScroll: MutableState<Boolean>,
    scrollGeneration: MutableIntState,
) {
    val versionTracker = remember { VersionTracker(contentVersion) }
    LaunchedEffect(state, itemCount, contentVersion) {
        val generation = scrollGeneration.intValue + 1
        scrollGeneration.intValue = generation
        state.onItemCountChanged(itemCount)
        if (versionTracker.value != contentVersion) {
            versionTracker.value = contentVersion
            state.onContentGrew()
        }
        if (state.isPinnedToBottom && itemCount > 0) {
            autoScroll.value = true
            try {
                followNewest(state = state, itemCount = itemCount)
            } finally {
                releaseAutoScroll(
                    autoScroll = autoScroll,
                    scrollGeneration = scrollGeneration,
                    generation = generation,
                    listState = state.listState,
                )
            }
        } else {
            autoScroll.value = false
        }
    }
}

@Composable
private fun JumpToLatestButton(
    hasUnreadContent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier =
            modifier
                .padding(bottom = jumpButtonBottomPadding)
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text = if (hasUnreadContent) NEW_MESSAGES_LABEL else JUMP_TO_LATEST_LABEL)
    }
}

@Composable
private fun ObserveUserScroll(
    state: MessageListState,
    autoScroll: State<Boolean>,
) {
    LaunchedEffect(state) {
        val listState = state.listState
        snapshotFlow {
            ScrollSnapshot(
                isScrollInProgress = listState.isScrollInProgress,
                canScrollForward = listState.canScrollForward,
                isAutoScroll = autoScroll.value,
            )
        }.collect { snapshot ->
            if (snapshot.isAutoScroll) return@collect
            if (snapshot.isScrollInProgress) {
                state.onUserScrolled(snapshot.canScrollForward)
            } else if (!state.isPinnedToBottom && !snapshot.canScrollForward) {
                state.onUserScrolled(false)
            }
        }
    }
}

private suspend fun followNewest(
    state: MessageListState,
    itemCount: Int,
) {
    val listState = state.listState
    val lastIndex = itemCount - 1
    if (lastIndex >= 0) {
        listState.scrollToItem(lastIndex)
        repeat(MAX_FOLLOW_MEASURE_PASSES) {
            withFrameNanos { }
            val layout = listState.layoutInfo
            val lastItem = layout.visibleItemsInfo.lastOrNull { it.index == lastIndex } ?: return
            val viewportEnd = layout.viewportEndOffset - layout.afterContentPadding
            val overflow = lastItem.offset + lastItem.size - viewportEnd
            if (overflow <= 0) return
            listState.scrollBy(overflow.toFloat())
        }
    }
}

private suspend fun releaseAutoScroll(
    autoScroll: MutableState<Boolean>,
    scrollGeneration: MutableIntState,
    generation: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    if (scrollGeneration.intValue != generation) return
    snapshotFlow { listState.isScrollInProgress }.first { !it }
    if (scrollGeneration.intValue == generation) {
        autoScroll.value = false
    }
}

private suspend fun jumpToLatest(
    state: MessageListState,
    itemCount: Int,
    animated: Boolean,
    autoScroll: MutableState<Boolean>,
    scrollGeneration: MutableIntState,
) {
    val generation = scrollGeneration.intValue + 1
    scrollGeneration.intValue = generation
    autoScroll.value = true
    try {
        if (animated) {
            state.scrollToBottom(animated = true)
        } else {
            followNewest(state = state, itemCount = itemCount)
            state.markPinnedToBottom()
        }
    } finally {
        releaseAutoScroll(
            autoScroll = autoScroll,
            scrollGeneration = scrollGeneration,
            generation = generation,
            listState = state.listState,
        )
    }
}

private class VersionTracker(
    initial: Any?,
) {
    var value: Any? = initial
}

private data class ScrollSnapshot(
    val isScrollInProgress: Boolean,
    val canScrollForward: Boolean,
    val isAutoScroll: Boolean,
)
