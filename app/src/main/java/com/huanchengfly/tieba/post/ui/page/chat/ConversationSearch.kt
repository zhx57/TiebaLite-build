package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme

@Composable
internal fun ConversationSearch(
    query: String,
    hint: String,
    count: Int,
    onChange: (String) -> Unit,
) {
    val colors = ExtendedTheme.colors
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        placeholder = { Text(hint, maxLines = 1, style = MaterialTheme.typography.body2) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textSecondary) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Outlined.Close, "清空搜索", tint = colors.textSecondary)
                }
            }
        },
        colors = TextFieldDefaults.textFieldColors(
            textColor = colors.text,
            cursorColor = colors.primary,
            placeholderColor = colors.textSecondary,
            backgroundColor = colors.bottomBarSurface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
    if (query.isNotBlank()) {
        Text(
            if (count == 0) "没有匹配的结果" else "找到 $count 项",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            style = MaterialTheme.typography.caption,
            color = colors.textSecondary,
        )
    }
}
