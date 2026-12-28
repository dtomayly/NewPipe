package org.schabi.newpipe.util

import org.junit.Assert.assertEquals
import org.junit.Test
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.stream.ContentAvailability
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

class StreamAvailabilityUtilTest {
    @Test
    fun onlyStreamsForMembersAreLeftOut() {
        val streams = ContentAvailability.entries.map { availability ->
            StreamInfoItem(0, "https://example.com/$availability", availability.name, StreamType.VIDEO_STREAM)
                .apply { contentAvailability = availability }
        }
        val channel = ChannelInfoItem(0, "https://example.com/channel", "channel")

        assertEquals(
            listOf("UNKNOWN", "AVAILABLE", "PAID", "UPCOMING", "channel"),
            StreamAvailabilityUtil.withoutMembersOnly(streams + channel).map { it.name }
        )
    }
}
