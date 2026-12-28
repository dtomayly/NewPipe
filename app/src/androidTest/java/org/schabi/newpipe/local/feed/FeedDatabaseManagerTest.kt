package org.schabi.newpipe.local.feed

import androidx.test.core.app.ApplicationProvider
import java.time.OffsetDateTime
import java.time.ZoneOffset
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.schabi.newpipe.database.AppDatabase
import org.schabi.newpipe.database.feed.model.FeedGroupEntity
import org.schabi.newpipe.database.subscription.SubscriptionEntity
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.DateWrapper
import org.schabi.newpipe.extractor.stream.ContentAvailability
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.testUtil.TestDatabase
import org.schabi.newpipe.testUtil.TrampolineSchedulerRule

class FeedDatabaseManagerTest {
    private lateinit var database: AppDatabase
    private lateinit var manager: FeedDatabaseManager
    private var subscriptionId = 0L

    @get:Rule
    val trampolineScheduler = TrampolineSchedulerRule()

    @Before
    fun setup() {
        database = TestDatabase.createReplacingNewPipeDatabase()
        manager = FeedDatabaseManager(ApplicationProvider.getApplicationContext())
        subscriptionId = database.subscriptionDAO().insert(
            SubscriptionEntity().apply {
                serviceId = ServiceList.YouTube.serviceId
                url = "https://www.youtube.com/channel/test"
                name = "Test"
            }
        )
    }

    @After
    fun cleanUp() {
        database.close()
    }

    private fun stream(name: String, type: StreamType) = StreamInfoItem(
        ServiceList.YouTube.serviceId,
        "https://www.youtube.com/watch?v=$name",
        name,
        type
    ).apply {
        uploaderName = "Test"
        if (type == StreamType.VIDEO_STREAM) {
            uploadDate = DateWrapper(OffsetDateTime.now(ZoneOffset.UTC).minusHours(1))
        }
    }

    private fun titlesInFeed() = manager
        .getStreams(
            groupId = FeedGroupEntity.GROUP_ALL_ID,
            includePlayedStreams = true,
            includePartiallyPlayedStreams = true,
            includeFutureStreams = true
        )
        .blockingGet(listOf())
        .map { it.stream.title }
        .toSet()

    private fun outdatedCount() = manager
        .outdatedSubscriptions(OffsetDateTime.now(ZoneOffset.UTC).minusHours(1))
        .blockingFirst()
        .size

    @Test
    fun completeUpdateReplacesLivestreams() {
        manager.upsertAll(
            subscriptionId,
            listOf(stream("video", StreamType.VIDEO_STREAM), stream("live", StreamType.LIVE_STREAM))
        )
        assertEquals(setOf("video", "live"), titlesInFeed())

        manager.upsertAll(subscriptionId, listOf(stream("video", StreamType.VIDEO_STREAM)))
        assertEquals(setOf("video"), titlesInFeed())
        assertEquals(0, outdatedCount())
    }

    @Test
    fun incompleteUpdateKeepsLivestreamsAndNeedsAnotherUpdate() {
        manager.upsertAll(subscriptionId, listOf(stream("live", StreamType.LIVE_STREAM)))
        assertEquals(0, outdatedCount())

        manager.upsertAll(
            subscriptionId,
            listOf(stream("video", StreamType.VIDEO_STREAM)),
            isComplete = false
        )
        assertEquals(setOf("video", "live"), titlesInFeed())
        assertEquals(1, outdatedCount())
    }

    @Test
    fun streamsForMembersAreShownOnceAvailableToEveryone() {
        fun update(availability: ContentAvailability) = manager.upsertAll(
            subscriptionId,
            listOf(
                stream("video", StreamType.VIDEO_STREAM),
                stream("early", StreamType.VIDEO_STREAM)
                    .apply { contentAvailability = availability }
            )
        )

        update(ContentAvailability.MEMBERSHIP)
        assertEquals(setOf("video"), titlesInFeed())

        update(ContentAvailability.AVAILABLE)
        assertEquals(setOf("video", "early"), titlesInFeed())

        // e.g. saved by an older version of the app
        update(ContentAvailability.MEMBERSHIP)
        assertEquals(setOf("video"), titlesInFeed())
    }
}
