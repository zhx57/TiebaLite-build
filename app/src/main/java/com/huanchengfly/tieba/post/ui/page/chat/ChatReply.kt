package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme

private const val PREFIX = "「回复 "

internal fun splitReply(text: String): Pair<String?, String> {
    if (!text.startsWith(PREFIX)) return null to text
    val line = text.substringBefore('\n').removeSuffix("\r")
    val body = text.substringAfter('\n', "")
    if (!line.endsWith("」") || line.length > 260 || body.isBlank()) return null to text
    val quote = line.removePrefix(PREFIX).dropLast(1)
    if (quote.substringBefore('：').isBlank() || quote.substringAfter('：', "").isBlank()) return null to text
    return quote to body
}

internal fun replyPreview(author: String, original: String): String {
    fun compact(value: String, limit: Int): String {
        val clean = value.trim().replace(Regex("\\s+"), " ").replace('」', '﹂')
        if (clean.codePointCount(0, clean.length) <= limit) return clean
        return clean.substring(0, clean.offsetByCodePoints(0, limit)) + "…"
    }
    return "${compact(author.ifBlank { "用户" }, 24)}：${compact(splitReply(original).second, 96)}"
}

internal fun withReply(quote: String?, body: String): String =
    if (quote.isNullOrBlank() || body.isBlank()) body else "$PREFIX$quote」\n$body"

@Composable
internal fun ReplyCard(quote: String, modifier: Modifier = Modifier, onCancel: (() -> Unit)? = null) {
    val colors = ExtendedTheme.colors
    Row(
        modifier.background(colors.primary.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = if (onCancel == null) 10.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.AutoMirrored.Outlined.Reply, "引用", Modifier.size(17.dp), tint = colors.primary)
        Text(quote, Modifier.weight(1f, fill = onCancel != null).padding(vertical = 8.dp),
            style = MaterialTheme.typography.caption, color = colors.textSecondary,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (onCancel != null) IconButton(onClick = onCancel) {
            Icon(Icons.Outlined.Close, "取消引用", tint = colors.textSecondary)
        }
    }
}
