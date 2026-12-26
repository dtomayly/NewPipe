package org.schabi.newpipe.local.feed.service

import androidx.annotation.StringRes
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.processors.BehaviorProcessor
import java.util.concurrent.atomic.AtomicBoolean
import org.schabi.newpipe.local.feed.service.FeedEventManager.Event.IdleEvent

object FeedEventManager {
    private var processor: BehaviorProcessor<Event> = BehaviorProcessor.create()
    private var ignoreUpstream = AtomicBoolean()
    private var eventsFlowable = processor.startWithItem(IdleEvent)

    fun postEvent(event: Event) {
        processor.onNext(event)
    }

    /**
     * Post an event of a load which was not started by the user, unless the user is currently being
     * shown the progress of a load they started.
     */
    fun postBackgroundEvent(event: Event) {
        val current = processor.value
        if (current !is Event.ProgressEvent || current.isBackground) {
            postEvent(event)
        }
    }

    fun events(): Flowable<Event> {
        return eventsFlowable.filter { !ignoreUpstream.get() }
    }

    fun reset() {
        ignoreUpstream.set(true)
        postEvent(IdleEvent)
        ignoreUpstream.set(false)
    }

    sealed class Event {
        data object IdleEvent : Event()
        data class ProgressEvent(
            val currentProgress: Int = -1,
            val maxProgress: Int = -1,
            @StringRes val progressMessage: Int = 0,
            val isBackground: Boolean = false
        ) : Event()

        data class SuccessResultEvent(val itemsErrors: List<Throwable> = emptyList()) : Event()
        data class ErrorResultEvent(val error: Throwable) : Event()
    }
}
