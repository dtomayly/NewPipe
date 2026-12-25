package org.schabi.newpipe.player

import android.net.Uri
import com.google.android.exoplayer2.upstream.DataSpec
import com.google.android.exoplayer2.upstream.HttpDataSource.InvalidResponseCodeException
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.schabi.newpipe.player.helper.ForbiddenStreamRetryPolicy
import org.schabi.newpipe.player.helper.ForbiddenStreamRetryPolicy.Companion.MAX_ATTEMPTS
import org.schabi.newpipe.player.helper.ForbiddenStreamRetryPolicy.Companion.MIN_PROGRESS_MILLIS
import org.schabi.newpipe.player.helper.ForbiddenStreamRetryPolicy.Companion.isForbidden

class ForbiddenStreamRetryPolicyTest {
    private val policy = ForbiddenStreamRetryPolicy()

    private fun fail(url: String = "a", position: Long = 60_000, serviceId: Int = 0): Boolean {
        return policy.shouldRetry(serviceId, url, position)
    }

    private fun useUpAttempts() = repeat(MAX_ATTEMPTS) { assertTrue(fail()) }

    @Test
    fun `Gives up after the maximum number of attempts and stays that way`() {
        useUpAttempts()
        assertFalse(fail())
        assertFalse(fail())
    }

    @Test
    fun `Small position changes do not make attempts available again`() {
        useUpAttempts()
        assertFalse(fail(position = 60_000 + MIN_PROGRESS_MILLIS - 1))
    }

    @Test
    fun `Playback progress makes attempts available again`() {
        useUpAttempts()
        assertTrue(fail(position = 60_000 + MIN_PROGRESS_MILLIS))
    }

    @Test
    fun `Seeking back makes attempts available again`() {
        useUpAttempts()
        assertTrue(fail(position = 0))
    }

    @Test
    fun `Attempts are counted per stream`() {
        useUpAttempts()
        assertTrue(fail(url = "b"))
        useUpAttempts()
        assertTrue(fail(serviceId = 1))
    }

    @Test
    fun `Reset makes attempts available again`() {
        useUpAttempts()
        policy.reset()
        assertTrue(fail())
    }

    @Test
    fun `Only HTTP 403 is detected, also when nested`() {
        assertTrue(isForbidden(httpError(403)))
        assertTrue(isForbidden(RuntimeException(IOException(httpError(403)))))
        assertFalse(isForbidden(RuntimeException(httpError(404))))
        assertFalse(isForbidden(IOException("403")))
    }

    private fun httpError(code: Int) = InvalidResponseCodeException(
        code,
        null,
        null,
        emptyMap(),
        DataSpec(mock(Uri::class.java)),
        ByteArray(0)
    )
}
