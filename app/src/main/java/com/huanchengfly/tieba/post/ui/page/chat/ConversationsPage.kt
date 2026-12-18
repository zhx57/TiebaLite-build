package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.runtime.saveable.rememberSaveable
import com.huanchengfly.tieba.post.repository.muteKey
import com.huanchengfly.tieba.post.repository.rememberMutedChats
import com.huanchengfly.tieba.post.repository.toggleChatMute
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.request.DisplayRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.huanchengfly.tieba.post.arch.hiltViewModel
import com.huanchengfly.tieba.post.models.database.ChatConversation
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ChatEntryPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ChatRoomPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalShouldLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.wear.*
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.accountNavIconIfCompact
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun ConversationsPage(navigator: DestinationsNavigator) {
    ProvideNavigator(navigator = navigator) {
        ConversationsPage(showBack = true)
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ConversationsPage(
    viewModel: ConversationsViewModel = hiltViewModel(),
    showBack: Boolean = false,
) {
    val navigator = LocalNavigator.current
    val accountUid = AccountUtil.LocalAccount.current?.uid?.toLongOrNull() ?: 0L
    val state by viewModel.state.collectAsState()
    val conversations = if (state.accountUid == accountUid) state.conversations else emptyList()
    var query by remember(accountUid) { mutableStateOf("") }
    val muted = rememberMutedChats(accountUid)
    val context = LocalContext.current
    var filter by rememberSaveable(accountUid) { mutableStateOf(0) }
    val results = conversations.filter {
        val matches = when (filter) {
            1 -> it.unreadCount > 0
            2 -> it.kind == "group"
            3 -> it.kind == "private"
            else -> true
        }
        matches && (it.name.contains(query.trim(), true) || it.summary.contains(query.trim(), true))
    }
    val loading = accountUid > 0L && (state.accountUid != accountUid || state.loading)
    val error = state.error.takeIf { state.accountUid == accountUid }
    val lifecycleOwner = LocalLifecycleOwner.current
    val shouldLoad = LocalShouldLoad.current
    LaunchedEffect(accountUid) { viewModel.bindAccount(accountUid) }
    LaunchedEffect(accountUid, lifecycleOwner, shouldLoad) {
        if (!shouldLoad || accountUid <= 0L) return@LaunchedEffect
        viewModel.bindAccount(accountUid)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refresh(accountUid)
                delay(30_000L)
            }
        }
    }
    if (LocalWear.current) {
        WearList {
            item { ConversationSearch(query, "搜索会话", results.size) { query = it } }
            item {
                WearAction(listOf("全部", "未读", "群聊", "私信")[filter], Icons.Outlined.ChatBubbleOutline, "点按切换 · ${results.size}") {
                    filter = (filter + 1) % 4
                }
            }
            if (results.isEmpty()) item {
                WearSection(if (loading) "加载中…" else if (accountUid <= 0) "请先登录" else error ?: "暂无会话")
            }
            items(results.size) { index ->
                val conversation = results[index]
                val key = muteKey(conversation.kind, conversation.conversationId)
                ConversationRow(
                    conversation, key in muted,
                    onMute = { context.toggleChatMute(accountUid, key) },
                    onOpen = {
                        when (conversation.kind) {
                            "group" -> navigator.navigate(ChatRoomPageDestination(
                                roomId = conversation.conversationId, roomName = conversation.name,
                                roomAvatar = conversation.avatar, fid = conversation.forumId))
                            "private" -> navigator.navigate(PrivateChatPageDestination(
                                peerUid = conversation.conversationId, peerName = conversation.name,
                                peerPortrait = conversation.avatar))
                        }
                    },
                    onPin = { viewModel.togglePinned(conversation) },
                    onHide = { viewModel.hide(conversation) },
                )
            }
            item { WearAction("发现群聊", Icons.Outlined.Group) { navigator.navigate(ChatEntryPageDestination) } }
            item { WearAction("找人", Icons.Outlined.PersonSearch) { navigator.navigate(SearchPageDestination) } }
            item { WearAction("刷新", Icons.Outlined.Refresh) { viewModel.retry(accountUid) } }
        }
        return
    }
    MyScaffold(
        topBar = {
            Toolbar(
                title = "聊天",
                navigationIcon = if (showBack) {
                    { BackNavigationIcon { navigator.navigateUp() } }
                } else accountNavIconIfCompact(),
                actions = {
                    IconButton(onClick = { navigator.navigate(ChatEntryPageDestination) }) {
                        Icon(Icons.Outlined.Group, "发现群聊")
                    }
                    IconButton(onClick = { navigator.navigate(SearchPageDestination) }) {
                        Icon(Icons.Outlined.PersonSearch, "找人")
                    }
                },
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { padding ->
        PullToRefreshLayout(
            refreshing = state.accountUid == accountUid && state.refreshing,
            onRefresh = { viewModel.retry(accountUid) },
        ) {
            MyLazyColumn(contentPadding = PaddingValues(vertical = 4.dp), modifier = Modifier.fillMaxSize().padding(padding)) {
                item(key = "conversation-search") {
                    ConversationSearch(query, "搜索会话或最近一条消息", results.size) { query = it }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val icons = listOf(Icons.Outlined.ChatBubbleOutline, Icons.Outlined.MarkChatUnread,
                            Icons.Outlined.Group, Icons.Outlined.Person)
                        listOf("全部", "未读", "群聊", "私信").forEachIndexed { index, label ->
                            val selected = filter == index
                            val colors = ExtendedTheme.colors
                            val tint = if (selected) colors.onPrimary else colors.textSecondary
                            Row(
                                Modifier.clip(CircleShape)
                                    .background(if (selected) colors.primary else colors.bottomBarSurface)
                                    .selectable(selected = selected, onClick = { filter = index })
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(icons[index], null, Modifier.size(16.dp), tint)
                                Text(label, color = tint, style = MaterialTheme.typography.body2)
                            }
                        }
                    }
                }
                if (loading && conversations.isEmpty()) {
                    item(key = "loading") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                if (error != null || (!loading && conversations.isEmpty())) {
                    item(key = "status") {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.padding(bottom = 12.dp).size(36.dp),
                                tint = ExtendedTheme.colors.primary)
                            Text(
                                error ?: if (accountUid <= 0L) "请先登录后查看聊天" else "暂无最近聊天，可发现群聊或搜索用户开始聊天",
                                color = ExtendedTheme.colors.textSecondary,
                            )
                            if (accountUid > 0L) {
                                TextButton(onClick = { viewModel.retry(accountUid) }) {
                                    Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                                    Text("刷新", Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
                if (conversations.isNotEmpty() && results.isEmpty() && query.isBlank()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(when (filter) {
                                1 -> "消息都看完了"
                                2 -> "暂无群聊"
                                else -> "暂无私信"
                            }, color = ExtendedTheme.colors.textSecondary)
                        }
                    }
                }
                items(results, key = { "${it.kind}:${it.conversationId}" }) { conversation ->
                    val key = muteKey(conversation.kind, conversation.conversationId)
                    ConversationRow(
                        conversation = conversation,
                        muted = key in muted,
                        onMute = { context.toggleChatMute(accountUid, key) },
                        onOpen = {
                            when (conversation.kind) {
                                "group" -> navigator.navigate(ChatRoomPageDestination(
                                    roomId = conversation.conversationId,
                                    roomName = conversation.name,
                                    roomAvatar = conversation.avatar,
                                    fid = conversation.forumId,
                                ))
                                "private" -> navigator.navigate(PrivateChatPageDestination(
                                    peerUid = conversation.conversationId,
                                    peerName = conversation.name,
                                    peerPortrait = conversation.avatar,
                                ))
                            }
                        },
                        onPin = { viewModel.togglePinned(conversation) },
                        onHide = { viewModel.hide(conversation) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conversation: ChatConversation,
    muted: Boolean,
    onMute: () -> Unit,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onHide: () -> Unit,
) {
    var menuOpen by remember(conversation.accountUid, conversation.kind, conversation.conversationId) { mutableStateOf(false) }
    if (LocalWear.current) {
        val group = conversation.kind == "group"
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(androidx.wear.compose.material3.MaterialTheme.colorScheme.surfaceContainer)
                .combinedClickable(onClick = onOpen, onLongClick = { menuOpen = true })
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(32.dp)) { ConversationAvatar(conversation.avatar, group) }
            Column(Modifier.weight(1f)) {
                androidx.wear.compose.material3.Text(conversation.name.ifBlank { if (group) "群聊" else "私信" },
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                androidx.wear.compose.material3.Text(splitReply(conversation.summary).second, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, style = androidx.wear.compose.material3.MaterialTheme.typography.bodySmall)
            }
            Column {
                if (conversation.unreadCount > 0) androidx.wear.compose.material3.Text(
                    if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString())
                if (muted) Icon(Icons.Outlined.NotificationsOff, "免打扰", Modifier.size(14.dp))
                if (conversation.pinned) Icon(Icons.Outlined.PushPin, "置顶", Modifier.size(14.dp))
            }
        }
        if (menuOpen) WearOverlay({ menuOpen = false }) {
            WearList {
                item { WearAction(if (muted) "恢复提醒" else "免打扰") { menuOpen = false; onMute() } }
                item { WearAction(if (conversation.pinned) "取消置顶" else "置顶") { menuOpen = false; onPin() } }
                item { WearAction("从最近移除", detail = "保留聊天记录") { menuOpen = false; onHide() } }
            }
        }
        return
    }
    Container {
        Box {
            Row(
                Modifier.fillMaxWidth()
                    .background(ExtendedTheme.colors.primary.copy(alpha = if (conversation.pinned) 0.06f else 0f))
                    .combinedClickable(onClick = onOpen, onLongClickLabel = "管理会话", onLongClick = { menuOpen = true })
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ConversationAvatar(conversation.avatar, conversation.kind == "group")
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        conversation.name.ifBlank { if (conversation.kind == "group") "群聊 ${conversation.conversationId}" else conversation.conversationId.toString() },
                        style = MaterialTheme.typography.subtitle1,
                        fontWeight = FontWeight.SemiBold,
                        color = ExtendedTheme.colors.text,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        splitReply(conversation.summary).second.ifBlank { if (conversation.kind == "group") "群聊" else "私信" },
                        style = MaterialTheme.typography.body2,
                        color = ExtendedTheme.colors.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (conversation.lastMessageTime > 0L) Text(
                        DateTimeUtils.getRelativeTimeString(LocalContext.current, conversation.lastMessageTime),
                        style = MaterialTheme.typography.caption, color = ExtendedTheme.colors.textSecondary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (muted) Icon(Icons.Outlined.NotificationsOff, "已免打扰", Modifier.size(16.dp),
                            tint = ExtendedTheme.colors.textSecondary)
                        if (conversation.pinned) Icon(Icons.Outlined.PushPin, "已置顶", Modifier.size(16.dp),
                            tint = ExtendedTheme.colors.textSecondary)
                        if (conversation.unreadCount > 0) Text(
                            if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                            modifier = Modifier.background(if (muted) ExtendedTheme.colors.bottomBarSurface else ExtendedTheme.colors.primary, CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.caption,
                            color = if (muted) ExtendedTheme.colors.textSecondary else ExtendedTheme.colors.onPrimary,
                        )
                    }
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(onClick = { menuOpen = false; onMute() }) {
                    Icon(if (muted) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff, null)
                    Text(if (muted) "取消免打扰" else "消息免打扰", Modifier.padding(start = 12.dp))
                }
                DropdownMenuItem(onClick = { menuOpen = false; onPin() }) {
                    Icon(Icons.Outlined.PushPin, null)
                    Text(if (conversation.pinned) "取消置顶" else "置顶", Modifier.padding(start = 12.dp))
                }
                DropdownMenuItem(onClick = { menuOpen = false; onHide() }) {
                    Icon(Icons.Outlined.VisibilityOff, null)
                    Text("从最近移除（保留聊天记录）", Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}

@Composable
internal fun ChatMuteButton(account: Long, kind: String, id: Long) {
    if (account <= 0 || id <= 0) return
    val context = LocalContext.current
    val key = muteKey(kind, id)
    val muted = key in rememberMutedChats(account)
    IconButton(onClick = {
        context.toggleChatMute(account, key)
        android.widget.Toast.makeText(context, if (muted) "已恢复消息提醒" else "已开启消息免打扰",
            android.widget.Toast.LENGTH_SHORT).show()
    }) {
        Icon(if (muted) Icons.Outlined.NotificationsOff else Icons.Outlined.Notifications,
            if (muted) "取消免打扰" else "消息免打扰")
    }
}

@Composable
internal fun ConversationAvatar(raw: String, group: Boolean) {
    val shape = if (group) RoundedCornerShape(16.dp) else CircleShape
    val colors = ExtendedTheme.colors
    val source = raw.trim()
    val url = when {
        source.isEmpty() || source == "null" -> ""
        source.startsWith("//") -> "https:$source"
        else -> StringUtil.getAvatarUrl(source)
    }
    Box(
        Modifier.size(50.dp).clip(shape).background(colors.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (group) Icons.Outlined.Group else Icons.Outlined.Person,
            if (group) "群聊" else "私信", Modifier.size(26.dp), tint = colors.primary)
        if (url.isNotEmpty()) {
            val context = LocalContext.current
            AsyncImage(
                request = remember(context, url) { DisplayRequest(context, url) { crossfade() } },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
