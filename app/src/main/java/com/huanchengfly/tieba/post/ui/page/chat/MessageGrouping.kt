package com.huanchengfly.tieba.post.ui.page.chat

import java.util.TimeZone

internal enum class MessageGrouping { TIMESTAMP, SENDER, CONTINUATION }

internal fun messageGrouping(
    time: Long,
    previous: Long?,
    sameSender: Boolean,
    zone: TimeZone = TimeZone.getDefault(),
): MessageGrouping {
    if (time <= 0L) return MessageGrouping.SENDER
    if (previous == null || previous <= 0L) return MessageGrouping.TIMESTAMP
    val gap = time - previous
    if (gap !in 0L until 300_000L ||
        (time + zone.getOffset(time)) / 86_400_000L !=
        (previous + zone.getOffset(previous)) / 86_400_000L
    ) return MessageGrouping.TIMESTAMP
    return if (sameSender && gap < 90_000L) MessageGrouping.CONTINUATION else MessageGrouping.SENDER
}
