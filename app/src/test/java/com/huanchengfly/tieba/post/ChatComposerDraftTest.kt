package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.huanchengfly.tieba.post.api.chat.http.ChatRoomListApi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ChatComposerDraftTest {
    @Test
    fun keepsNewTextCursorAndCompositionAfterSaving() {
        val draft = TextFieldValue("你好ni", selection = TextRange(4), composition = TextRange(2, 4))
        val next = draft.afterPersisting("你好")
        assertEquals("ni", next.text)
        assertEquals(TextRange(2), next.selection)
        assertEquals(TextRange(0, 2), next.composition)
    }

    @Test
    fun neverClearsReplacedTextOrAnotherAccountsDraft() {
        val replacement = TextFieldValue("第二句")
        assertSame(replacement, replacement.afterPersisting("第一句"))
        assertEquals("", replacement.afterPersisting("第二句").text)
        val state = PrivateChatUiState(accountUid = 10, peerUid = 20)
        val failed = PrivateChatPartialChange.Send.Failure(0, Exception(), 11, 20, "other")
        assertSame(state, failed.reduce(state))
        assertEquals("other", failed.copy(accountUid = 10).reduce(state).failedDraftId)
    }

    @Test
    fun roomAvatarPrefersRoomInfoAndFallsBackToOuterRecord() {
        val response = JSONObject("""{"data":{"room_list":[
            {"room_id":"11","avatar":"outer","room_info":{"avatar":"inner"}},
            {"room_id":"12","avatar":"fallback","room_info":{"avatar":null}}
        ]}}""")
        assertEquals(listOf("inner", "fallback"), ChatRoomListApi.parseSubscriptionRooms(response).map { it.avatar })
    }
}
