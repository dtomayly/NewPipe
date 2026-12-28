package org.schabi.newpipe.util

import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.stream.ContentAvailability
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/**
 * Helps to leave out streams which can't be played (yet), as there is no way to log in.
 */
object StreamAvailabilityUtil {
    /**
     * @return whether only paying members of the channel can watch the stream at the moment; the
     * uploader may make it available to everyone later
     */
    @JvmStatic
    fun isForMembersOnly(item: InfoItem): Boolean {
        return item is StreamInfoItem &&
            item.contentAvailability == ContentAvailability.MEMBERSHIP
    }

    @JvmStatic
    fun <T : InfoItem> withoutMembersOnly(items: List<T>): List<T> {
        return items.filterNot { isForMembersOnly(it) }
    }
}
