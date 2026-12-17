package com.huanchengfly.tieba.post.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.huanchengfly.tieba.post.models.database.ChatConversation

internal fun muteKey(kind: String, id: Long) = "$kind:$id"

internal fun List<ChatConversation>.alertCount(account: Long, muted: Set<String>): Long =
    sumOf {
        if (it.accountUid == account && muteKey(it.kind, it.conversationId) !in muted)
            it.unreadCount.coerceAtLeast(0).toLong() else 0L
    }

private fun Context.mutePreferences() = getSharedPreferences("chat_mutes", Context.MODE_PRIVATE)

internal fun Context.mutedChats(account: Long): Set<String> =
    mutePreferences().getStringSet(account.toString(), emptySet()).orEmpty()

internal fun Context.toggleChatMute(account: Long, key: String) {
    if (account <= 0L) return
    val current = mutedChats(account)
    val next = if (key in current) current - key else current + key
    mutePreferences().edit().putStringSet(account.toString(), next).apply()
}

@Composable
internal fun rememberMutedChats(account: Long): Set<String> {
    val context = LocalContext.current.applicationContext
    var muted by remember(context, account) { mutableStateOf(context.mutedChats(account)) }
    DisposableEffect(context, account) {
        val preferences = context.mutePreferences()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == account.toString()) muted = context.mutedChats(account)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        muted = context.mutedChats(account)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return muted
}
