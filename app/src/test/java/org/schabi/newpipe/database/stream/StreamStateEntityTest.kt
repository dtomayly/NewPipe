package org.schabi.newpipe.database.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.database.stream.model.StreamStateEntity

class StreamStateEntityTest {

    private fun isResumable(progressSeconds: Long, durationSeconds: Long): Boolean {
        return StreamStateEntity(1, progressSeconds * 1000).isResumable(durationSeconds)
    }

    @Test
    fun `short video stopped in its last minute is resumed`() {
        // 3:05 of 4:00 already counts as watched, but there is still something to see
        assertTrue(StreamStateEntity(1, 185_000).isFinished(240))
        assertTrue(isResumable(185, 240))
        assertTrue(isResumable(227, 240))
    }

    @Test
    fun `short video stopped right before its end is restarted`() {
        assertFalse(isResumable(228, 240))
        assertFalse(isResumable(240, 240))
    }

    @Test
    fun `long video is restarted only in its last minute`() {
        assertTrue(isResumable(3600 - 61, 3600))
        assertFalse(isResumable(3600 - 60, 3600))
    }

    @Test
    fun `video which was played to the end is restarted`() {
        // the player saves duration + 1 when a stream completes
        assertFalse(isResumable(241, 240))
    }

    @Test
    fun `barely started video is not resumed`() {
        assertFalse(isResumable(5, 240))
        assertTrue(isResumable(6, 240))
    }

    @Test
    fun `unknown duration and livestreams are not resumed`() {
        assertFalse(isResumable(100, 0))
        assertFalse(isResumable(100, -1))
    }
}
