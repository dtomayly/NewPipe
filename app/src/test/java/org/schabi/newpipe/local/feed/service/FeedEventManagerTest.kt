package org.schabi.newpipe.local.feed.service

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.schabi.newpipe.local.feed.service.FeedEventManager.Event.IdleEvent
import org.schabi.newpipe.local.feed.service.FeedEventManager.Event.ProgressEvent
import org.schabi.newpipe.local.feed.service.FeedEventManager.Event.SuccessResultEvent

class FeedEventManagerTest {
    private val userProgress = ProgressEvent(1, 10)
    private val backgroundProgress = ProgressEvent(2, 20, isBackground = true)
    private val success = SuccessResultEvent()

    @Before
    @After
    fun reset() = FeedEventManager.reset()

    @Test
    fun `Progress and end of a load in background are shown`() {
        val events = FeedEventManager.events().test()

        FeedEventManager.postBackgroundEvent(backgroundProgress)
        FeedEventManager.postBackgroundEvent(success)

        events.assertValues(IdleEvent, IdleEvent, backgroundProgress, success)
    }

    @Test
    fun `Feed opened during a load in background gets its progress`() {
        FeedEventManager.postBackgroundEvent(backgroundProgress)

        FeedEventManager.events().test().assertValues(IdleEvent, backgroundProgress)
    }

    @Test
    fun `Load in background does not interfere with the load of the user`() {
        FeedEventManager.postBackgroundEvent(backgroundProgress)
        FeedEventManager.postEvent(userProgress)
        val events = FeedEventManager.events().test()

        FeedEventManager.postBackgroundEvent(backgroundProgress)
        FeedEventManager.postBackgroundEvent(success)

        events.assertValues(IdleEvent, userProgress)
    }

    @Test
    fun `Load in background is shown again after the load of the user`() {
        FeedEventManager.postEvent(userProgress)
        FeedEventManager.postEvent(success)
        FeedEventManager.reset()
        val events = FeedEventManager.events().test()

        FeedEventManager.postBackgroundEvent(backgroundProgress)

        events.assertValues(IdleEvent, IdleEvent, backgroundProgress)
    }
}
