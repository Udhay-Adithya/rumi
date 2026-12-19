package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MessageListStateTest {
    @Test
    fun tracksItemCountAndGrowth() {
        val state = MessageListState()
        state.onItemCountChanged(3)
        state.onItemCountChanged(5)

        assertEquals(5, state.itemCount)
        assertTrue(state.isPinnedToBottom)
        assertFalse(state.hasUnreadContent)
    }

    @Test
    fun scrollingAwayStopsFollowingAndNewContentBecomesUnread() {
        val state = MessageListState()
        state.onItemCountChanged(2)

        state.onUserScrolled(canScrollForward = true)
        state.onItemCountChanged(3)
        state.onContentGrew()

        assertFalse(state.isPinnedToBottom)
        assertTrue(state.hasUnreadContent)
    }

    @Test
    fun returningToBottomClearsUnreadState() {
        val state = MessageListState()
        state.onItemCountChanged(2)
        state.onUserScrolled(canScrollForward = true)
        state.onContentGrew()

        state.onUserScrolled(canScrollForward = false)

        assertTrue(state.isPinnedToBottom)
        assertFalse(state.hasUnreadContent)
    }

    @Test
    fun contentGrowthWhilePinnedDoesNotCreateUnreadState() {
        val state = MessageListState()
        state.onItemCountChanged(1)

        state.onContentGrew()
        state.onItemCountChanged(2)

        assertFalse(state.hasUnreadContent)
        assertTrue(state.isPinnedToBottom)
    }

    @Test
    fun negativeCountsAreCoercedToZero() {
        val state = MessageListState()
        state.onItemCountChanged(-4)

        assertEquals(0, state.itemCount)
    }
}
