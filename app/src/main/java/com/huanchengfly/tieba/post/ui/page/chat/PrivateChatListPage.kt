package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.services.NotifyJobService
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay

/**
 * 私信会话列表页。
 */
@Composable
fun PrivateChatListPage(
    viewModel: PrivateChatListViewModel = pageViewModel(),
) {
    val cookie = remember { AccountUtil.getCookie().orEmpty() }
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val sessions by viewModel.uiState.collectPartialAsState(
        prop1 = PrivateChatListUiState::sessions,
        initial = persistentListOf(),
    )
    val lazyListState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, sessions) {
        sessions.filter {
            it.peerName.contains(query.trim(), true) || it.lastMessage.contains(query.trim(), true)
        }
    }

    LaunchedEffect(Unit) {
        context.sendBroadcast(
            Intent(NotifyJobService.ACTION_CLEAR_PRIVATE)
                .setPackage(context.packageName),
        )
    }

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.bindPushNotify(cookie)
        viewModel.send(PrivateChatListUiIntent.Load(cookie))
        viewModel.initialized = true
    }

    // 页面存活期间定时静默刷新会话列表，收到新私信时也会即时刷新
    LaunchedEffect(cookie) {
        while (true) {
            delay(5_000)
            viewModel.send(PrivateChatListUiIntent.Poll(cookie))
        }
    }

    MyLazyColumn(
        contentPadding = PaddingValues(vertical = 4.dp),
        state = lazyListState,
    ) {
        item(key = "private-search") {
            ConversationSearch(query, "搜索联系人或最近一条消息", results.size) { query = it }
        }
        items(items = results, key = { it.peerUid }) { session ->
            Container {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .debounceClickable(onClick = {
                            navigator.navigate(
                                PrivateChatPageDestination(
                                    peerUid = session.peerUid,
                                    peerName = session.peerName,
                                    peerPortrait = session.peerPortrait,
                                )
                            )
                        })
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(session.peerPortrait),
                        size = Sizes.Medium,
                        contentDescription = null,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = session.peerName.ifBlank { session.peerUid.toString() },
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                style = MaterialTheme.typography.subtitle1,
                                fontWeight = FontWeight.SemiBold,
                                color = ExtendedTheme.colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (session.lastTime > 0) {
                                Text(
                                    text = DateTimeUtils.getRelativeTimeString(context, session.lastTime),
                                    style = MaterialTheme.typography.caption,
                                    color = ExtendedTheme.colors.textSecondary,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                        Text(
                            text = session.lastMessage,
                            style = MaterialTheme.typography.body2,
                            color = ExtendedTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
