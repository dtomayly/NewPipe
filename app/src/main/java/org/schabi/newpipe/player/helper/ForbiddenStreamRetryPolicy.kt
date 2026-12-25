/*
 * SPDX-FileCopyrightText: 2026 NewPipe contributors <https://newpipe.net>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.player.helper

import com.google.android.exoplayer2.upstream.HttpDataSource.InvalidResponseCodeException
import java.net.HttpURLConnection
import kotlin.math.abs

/**
 * Decides whether playback should be retried with freshly extracted stream URLs after the server
 * refused the current ones with HTTP 403.
 *
 * YouTube only enforces poTokens on some sessions. The URLs of an affected session work for about
 * the first minute of a stream and are then always refused, so retrying them is useless, but
 * extracting the stream again opens a new session, which will likely not be affected. Since the new
 * session might be affected too, a few attempts are allowed. The number of attempts is limited so
 * that a stream which is always refused does not cause endless requests.
 */
class ForbiddenStreamRetryPolicy {
    private var lastStream: Pair<Int, String>? = null
    private var lastPositionMillis = 0L
    private var attempts = 0

    /**
     * Registers a refused stream, and uses up an attempt if there is any left.
     *
     * Attempts are counted per stream, and are all available again once the playback position has
     * changed noticeably since the last failure, as that means playback worked in the meantime (or
     * that the user seeked).
     *
     * @return whether to extract the stream again and resume playback from [positionMillis]
     */
    fun shouldRetry(serviceId: Int, url: String, positionMillis: Long): Boolean {
        val stream = serviceId to url
        if (stream != lastStream || abs(positionMillis - lastPositionMillis) >= MIN_PROGRESS_MILLIS) {
            attempts = 0
        }
        lastStream = stream
        lastPositionMillis = positionMillis

        if (attempts >= MAX_ATTEMPTS) {
            return false
        }
        attempts++
        return true
    }

    /** Makes all attempts available again, to be called when the user starts a new playback. */
    fun reset() {
        lastStream = null
        lastPositionMillis = 0
        attempts = 0
    }

    companion object {
        const val MAX_ATTEMPTS = 3
        const val MIN_PROGRESS_MILLIS = 10_000L

        /** @return whether [error] was caused by a server replying with HTTP 403 */
        @JvmStatic
        fun isForbidden(error: Throwable): Boolean = generateSequence(error) { it.cause }
            .filterIsInstance<InvalidResponseCodeException>()
            .any { it.responseCode == HttpURLConnection.HTTP_FORBIDDEN }
    }
}
