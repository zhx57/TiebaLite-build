package com.huanchengfly.tieba.post.ui.page.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.chat.SendState
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.ui.common.PbContentText
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * 聊天消息行，群聊与私信共用。
 *
 * 结构参考 JetChat 与 compose_chat：整行按收发方靠左/靠右，自己消息的状态指示器
 * 放在气泡左侧同一个内层 Row 里，固定宽度不参与 weight，避免气泡宽度抖动。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageRow(
    text: String,
    isSelf: Boolean,
    senderName: String,
    avatarUrl: String,
    msgTime: Long,
    previousTime: Long?,
    sameSender: Boolean,
    showSenderName: Boolean,
    sendState: SendState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    images: List<String> = emptyList(),
    transportAccepted: Boolean = false,
    onAvatarClick: () -> Unit = {},
    onAvatarLongClick: (() -> Unit)? = null,
) {
    val bubbleColor = if (isSelf) ExtendedTheme.colors.primary else ExtendedTheme.colors.chip
    val textColor = if (isSelf) ExtendedTheme.colors.onPrimary else ExtendedTheme.colors.onChip
    val hasImages = images.isNotEmpty()
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val compact = screenWidth < 360
    val grouping = messageGrouping(msgTime, previousTime, sameSender)
    val grouped = grouping == MessageGrouping.CONTINUATION
    val context = LocalContext.current
    val copyMessage = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("message", text))
        Toast.makeText(context, R.string.chat_message_copied, Toast.LENGTH_SHORT).show()
    }
    val displayText = when {
        hasImages -> text
        else -> text.ifBlank { stringResource(id = R.string.text_chat_unsupported_message) }
    }

    if (grouping == MessageGrouping.TIMESTAMP) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val pattern = android.text.format.DateFormat.getBestDateTimePattern(
                Locale.getDefault(),
                (if (android.text.format.DateUtils.isToday(msgTime)) "" else "yMMMd") +
                    if (android.text.format.DateFormat.is24HourFormat(context)) "Hm" else "hm",
            )
            Text(
                text = remember(msgTime, pattern, LocalConfiguration.current) {
                    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(msgTime))
                },
                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                style = MaterialTheme.typography.caption,
                color = ExtendedTheme.colors.textSecondary,
            )
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 6.dp else 12.dp)
            .padding(top = if (grouped) 4.dp else 12.dp),
        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isSelf && grouped) {
            Spacer(Modifier.width(48.dp))
        } else if (!isSelf) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAvatarClick,
                        onLongClick = onAvatarLongClick,
                        onLongClickLabel = if (onAvatarLongClick != null) "提及此成员" else null,
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                Avatar(
                    data = StringUtil.getAvatarUrl(avatarUrl),
                    size = Sizes.Small,
                    contentDescription = "$senderName 的头像",
                )
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = (screenWidth * 0.76f).dp.coerceAtMost(480.dp))
                .padding(horizontal = if (compact) 4.dp else 8.dp),
            horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showSenderName && !isSelf && !grouped) Text(
                text = senderName,
                style = MaterialTheme.typography.caption,
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            val menuState = rememberMenuState()
            LongClickMenu(
                enabled = text.isNotBlank(),
                menuState = menuState,
                menuContent = {
                    if (text.isNotBlank()) {
                        DropdownMenuItem(onClick = {
                            copyMessage()
                            menuState.expanded = false
                        }) {
                            Text(stringResource(R.string.chat_message_copy))
                        }
                    }
                },
                content = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isSelf) {
                            ChatSendStateIndicator(
                                state = sendState,
                                transportAccepted = transportAccepted,
                                onRetryClick = onRetryClick,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (hasImages) ChatMessageImages(images, isSelf)
                            if (!hasImages || text.isNotBlank()) {
                                val shape = RoundedCornerShape(
                                    topStart = if (!isSelf && !grouped) 5.dp else 18.dp,
                                    topEnd = if (isSelf && !grouped) 5.dp else 18.dp,
                                    bottomStart = 18.dp,
                                    bottomEnd = 18.dp,
                                )
                                PbContentText(
                                    text = displayText,
                                    modifier = Modifier
                                        .clip(shape)
                                        .background(bubbleColor)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    color = textColor,
                                    style = MaterialTheme.typography.body1.copy(lineHeight = 23.sp),
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}

/**
 * 图片消息内容。
 *
 * 群聊图片地址是完整的 CDN 链接，直接交给 NetworkImage 加载；
 * 传入 photoViewData 后点击即可全屏查看大图。
 */
@Composable
private fun ChatMessageImages(
    images: List<String>,
    isSelf: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val radius = context.appPreferences.radius.dp
    val picItems = remember(images) {
        images.mapIndexed { index, url ->
            PicItem(
                picId = index.toString(),
                picIndex = index,
                url = url,
                originUrl = url,
                showOriginBtn = false,
                originSize = 0,
            )
        }
    }
    val single = images.size == 1
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start,
    ) {
        images.forEachIndexed { index, url ->
            NetworkImage(
                imageUri = url,
                contentDescription = stringResource(id = R.string.desc_image),
                modifier = Modifier
                    .focusable()
                    .clip(RoundedCornerShape(radius))
                    .size(if (single) 180.dp else 96.dp),
                photoViewData = PhotoViewData(
                    picItems = picItems,
                    index = index,
                ),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/**
 * 打开用户资料卡。
 *
 * UserProfilePage 的目标地带有 ExperimentalMaterialApi 注解，
 * 统一在这里 OptIn，避免每个调用点各写一遍。
 */
@OptIn(ExperimentalMaterialApi::class)
fun navigateToUserProfile(navigator: DestinationsNavigator, uid: Long) {
    navigator.navigate(UserProfilePageDestination(uid))
}

/**
 * 传输阶段转圈，ACK 后静默核对回显；失败显示感叹号并可点击重发。
 *
 * 固定 20dp，三种状态位置一致，切换时不会引起布局跳动。
 */
@Composable
private fun ChatSendStateIndicator(
    state: SendState,
    transportAccepted: Boolean,
    onRetryClick: () -> Unit,
) {
    Box(modifier = Modifier.size(20.dp)) {
        when (state) {
            SendState.SENDING -> {
                if (!transportAccepted) CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 2.dp,
                    color = ExtendedTheme.colors.textSecondary,
                )
            }

            SendState.FAILED -> IconButton(
                onClick = onRetryClick,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = stringResource(id = R.string.btn_resend),
                    tint = MaterialTheme.colors.error,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            SendState.SENT -> Unit
        }
    }
}
