package com.huanchengfly.tieba.post.ui.page.chat

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageGroupingTest {
    private val zone = TimeZone.getTimeZone("GMT+08:00")
    private val time = 1_700_000_000_000L

    @Test
    fun onlySameSenderContinuesWithinNinetySeconds() {
        assertEquals(MessageGrouping.CONTINUATION, messageGrouping(time, time - 89_999, true, zone))
        assertEquals(MessageGrouping.SENDER, messageGrouping(time, time - 90_000, true, zone))
        assertEquals(MessageGrouping.SENDER, messageGrouping(time, time, false, zone))
    }

    @Test
    fun fiveMinutesOrDayChangeStartsSection() {
        assertEquals(MessageGrouping.SENDER, messageGrouping(time, time - 299_999, false, zone))
        assertEquals(MessageGrouping.TIMESTAMP, messageGrouping(time, time - 300_000, true, zone))
        val midnight = 16 * 3_600_000L
        assertEquals(MessageGrouping.TIMESTAMP, messageGrouping(midnight, midnight - 1, true, zone))
    }

    @Test
    fun missingAndReorderedMessagesDoNotMerge() {
        assertEquals(MessageGrouping.TIMESTAMP, messageGrouping(time, null, true, zone))
        assertEquals(MessageGrouping.TIMESTAMP, messageGrouping(time, time + 1, true, zone))
        assertEquals(MessageGrouping.SENDER, messageGrouping(0L, time, true, zone))
    }
}
