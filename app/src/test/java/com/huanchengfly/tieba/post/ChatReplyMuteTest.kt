package com.huanchengfly.tieba.post.ui.page.chat

import com.huanchengfly.tieba.post.models.database.ChatConversation
import com.huanchengfly.tieba.post.repository.alertCount
import com.huanchengfly.tieba.post.repository.muteKey
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatReplyMuteTest {
    @Test
    fun replyIsReadableAndDoesNotNest() {
        val quote = replyPreview("小明", "第一行\n第二行")
        val sent = withReply(quote, "收到\n谢谢")
        assertEquals("「回复 小明：第一行 第二行」\n收到\n谢谢", sent)
        assertEquals(quote to "收到\n谢谢", splitReply(sent))
        assertEquals("小红：收到 谢谢", replyPreview("小红", sent))
        assertEquals("普通内容", withReply(null, "普通内容"))
        assertEquals(null to "「回复 消息」\n正文", splitReply("「回复 消息」\n正文"))
        assertEquals("", withReply(quote, ""))
    }

    @Test
    fun truncationPreservesUnicode() {
        val quote = replyPreview("小明", "🌸".repeat(120))
        assertEquals("小明：" + "🌸".repeat(96) + "…", quote)
        assertEquals(quote, splitReply(withReply(quote, "好")).first)
    }

    @Test
    fun muteOnlyAffectsAlertsForMatchingConversation() {
        val conversations = listOf(
            ChatConversation(1, "group", 7, unreadCount = 5),
            ChatConversation(1, "private", 7, unreadCount = 2),
            ChatConversation(2, "private", 7, unreadCount = 9),
        )
        assertEquals(2L, conversations.alertCount(1, setOf(muteKey("group", 7))))
        assertEquals(5L, conversations.alertCount(1, setOf(muteKey("private", 7))))
        assertEquals(7L, conversations.alertCount(1, emptySet()))
        assertEquals(9L, conversations.alertCount(2, emptySet()))
    }
}
