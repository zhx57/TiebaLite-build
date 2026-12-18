package com.huanchengfly.tieba.post.ui.page.chat

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.huanchengfly.tieba.post.ui.wear.*
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.AlertDialog
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.chat.ChatMention
import com.huanchengfly.tieba.post.api.models.chat.ChatRobot
import com.huanchengfly.tieba.post.api.models.chat.ChatRoomMessage
import com.huanchengfly.tieba.post.utils.rememberChatImagePicker
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.Emoticon
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

/** 触发加载更早消息所需的全部状态快照。 */
private data class LoadMoreSignal(
    val lastVisible: Int,
    val total: Int,
    val hasMore: Boolean,
    val loading: Boolean,
    val oldestMsgId: Long,
)

/**
 * 群聊消息页。
 *
 * UI 只做渲染，所有合并、去重、状态流转都在 ViewModel 完成。
 * 列表按 JetChat 的标准做法：reverseLayout + 倒序数据，index 0 贴屏幕底部。
 */
@Destination
@Composable
fun ChatRoomPage(
    navigator: DestinationsNavigator,
    roomId: Long,
    roomName: String = "",
    fid: Long = 0L,
    roomAvatar: String = "",
    viewModel: ChatRoomViewModel = pageViewModel(),
) {
    val context = LocalContext.current
    val account = LocalAccount.current
    val accountUid = account?.uid?.toLongOrNull() ?: 0L
    DisposableEffect(viewModel, roomId, accountUid) {
        onDispose {
            viewModel.closeSendSession()
            viewModel.send(ChatRoomUiIntent.Stop(roomId, accountUid))
        }
    }
    LaunchedEffect(viewModel, roomId, accountUid) {
        viewModel.send(ChatRoomUiIntent.Load(roomId, accountUid, roomName, fid, account?.bduss.orEmpty(), roomAvatar))
    }

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::isLoading,
        initial = true,
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::isLoadingMore,
        initial = false,
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::hasMore,
        initial = true,
    )
    val messages by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::messages,
        initial = persistentListOf(),
    )

    val robots by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::robots, initial = persistentListOf(),
    )
    val isLoadingRobots by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::isLoadingRobots, initial = false,
    )
    val robotError by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::robotError, initial = null,
    )
    val sendRequestId by viewModel.uiState.collectPartialAsState(
        prop1 = ChatRoomUiState::sendRequestId, initial = 0L,
    )
    val chatState by viewModel.uiState.collectAsState()
    fun canSend(): Boolean = viewModel.uiState.value.let {
        it.ready && it.sessionToken == chatState.sessionToken && accountUid > 0 &&
            it.accountUid == accountUid && it.roomId == roomId &&
            com.huanchengfly.tieba.post.utils.AccountUtil.getUid()?.toLongOrNull() == accountUid
    }
    var pendingDraftId by rememberSaveable(roomId, accountUid) { mutableStateOf<String?>(null) }
    var pendingDraftText by rememberSaveable(roomId, accountUid) { mutableStateOf("") }
    var quote by rememberSaveable(roomId, accountUid) { mutableStateOf<String?>(null) }
    var pendingQuote by rememberSaveable(roomId, accountUid) { mutableStateOf<String?>(null) }
    val composerEnabled = chatState.ready && chatState.accountUid == accountUid &&
        chatState.roomId == roomId && accountUid > 0
    var photoSession by rememberSaveable { mutableStateOf<String?>(null) }
    var photoRoom by rememberSaveable { mutableStateOf<Long?>(null) }
    var photoAccount by rememberSaveable { mutableStateOf<Long?>(null) }
    val pickPhoto = rememberChatImagePicker { uri ->
        val acc = account
        val matches = photoSession == viewModel.uiState.value.sessionToken &&
            photoRoom == roomId && photoAccount == accountUid
        photoSession = null
        photoRoom = null
        photoAccount = null
        if (uri != null && acc != null && matches && canSend()) {
            viewModel.send(ChatRoomUiIntent.Send(
                roomId = roomId,
                text = "",
                forumId = fid,
                bduss = acc.bduss,
                selfName = acc.nameShow ?: acc.name,
                selfPortrait = acc.portrait,
                selfUid = acc.uid.toLongOrNull() ?: 0L,
                cuidGalaxy2 = CuidUtils.getNewCuid(),
                photoUri = uri,
                sessionToken = chatState.sessionToken,
            ))
        }
    }
    var input by rememberSaveable(roomId, accountUid, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    var mentions by rememberSaveable(roomId, accountUid, stateSaver = ChatMentionsSaver) {
        mutableStateOf(emptyList<ChatMention>())
    }
    var robotSkill by rememberSaveable(roomId, accountUid) { mutableStateOf<Int?>(null) }
    var robotTargetUk by rememberSaveable(roomId, accountUid) { mutableStateOf<String?>(null) }
    var robotCommandName by rememberSaveable(roomId, accountUid) { mutableStateOf("") }
    var picker by remember { mutableStateOf<String?>(null) }
    var showEmoticonPanel by remember { mutableStateOf(false) }
    var resendTarget by remember(roomId, accountUid) { mutableStateOf<ChatRoomMessage?>(null) }
    LaunchedEffect(chatState.completedDraftId, chatState.sessionToken, chatState.ready) {
        if (pendingDraftId != null && pendingDraftId == chatState.completedDraftId && chatState.accountUid == accountUid &&
            chatState.roomId == roomId) {
            if (chatState.draftPersisted && quote == pendingQuote) quote = null
            if (chatState.draftPersisted && input.text.startsWith(pendingDraftText)) {
                input = input.afterPersisting(pendingDraftText)
                mentions = emptyList()
                robotSkill = null
                robotTargetUk = null
                robotCommandName = ""
            }
            pendingDraftId = null
        } else if (!chatState.ready) {
            pendingDraftId = null
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, roomId, accountUid) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_STOP) {
                viewModel.send(ChatRoomUiIntent.Visibility(roomId, accountUid, event == Lifecycle.Event.ON_START))
            }
            if (event == Lifecycle.Event.ON_STOP) {
                showEmoticonPanel = false
                picker = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            showEmoticonPanel = false
            picker = null
        }
    }
    val mentionCandidates = remember(messages, robots) {
        (robots.map { it.user } + messages.asReversed().mapNotNull { message ->
            message.senderBaiduUk.takeIf { it.isNotBlank() && message.senderName.isNotBlank() }
                ?.let { ChatMention(message.senderUid, it, message.senderName, message.senderPortrait) }
        } + messages.flatMap { it.mentions }).distinctBy { it.baiduUk }
    }
    fun updateInput(value: TextFieldValue) {
        input = value
        mentions = mentions.filter {
            Regex("@${Regex.escape(it.name)}(?=\\s|$)").containsMatchIn(value.text)
        }
        val target = mentions.firstOrNull { it.baiduUk == robotTargetUk }
        if (target == null || !matchesRobotCommand(value.text, target.name, robotCommandName)) {
            robotSkill = null
            robotTargetUk = null
            robotCommandName = ""
        }
    }
    fun insertMention(user: ChatMention, command: String = "") {
        val token = "@${user.name} "
        val addition = token + command
        val start = if (command.isNotBlank() && input.selection.collapsed &&
            input.text.take(input.selection.start).endsWith(token)
        ) input.selection.start - token.length else if (input.selection.collapsed && input.selection.start > 0 &&
            input.text[input.selection.start - 1] == '@'
        ) input.selection.start - 1 else input.selection.min
        val end = input.selection.max
        updateInput(TextFieldValue(
            input.text.replaceRange(start, end, addition),
            TextRange(start + addition.length),
        ))
        mentions = (mentions + user).distinctBy { it.baiduUk }
    }

    LaunchedEffect(roomId, accountUid) { viewModel.send(ChatRoomUiIntent.LoadRobots(roomId)) }

    val listState = rememberLazyListState()
    // 倒序数据：index 0 是最新消息，贴在底部
    val reversedMessages = remember(messages) { messages.asReversed() }

    val jumpToLatest = FollowLatestChatMessage(listState, roomId, sendRequestId)

    // 首次 Load 已经负责当前页，仅在页面可见时按固定间隔触发后续轮询。
    LaunchedEffect(roomId, accountUid, viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(2_000)
                viewModel.send(ChatRoomUiIntent.Poll(roomId, accountUid))
            }
        }
    }

    // 滑到视觉顶部时加载更早消息。
    // 把 hasMore / isLoadingMore / 消息数都纳入 snapshotFlow 的输入，
    // 这样加载完成后若仍停在顶部会自动继续取下一页，不会出现"划到顶不加载"。
    LaunchedEffect(roomId, accountUid) {
        snapshotFlow {
            val info = listState.layoutInfo
            LoadMoreSignal(
                lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0,
                total = info.totalItemsCount,
                hasMore = hasMore,
                loading = isLoadingMore,
                oldestMsgId = messages.firstOrNull()?.msgId ?: 0L,
            )
        }
            .distinctUntilChanged()
            .collect { signal ->
                if (!signal.hasMore || signal.loading) return@collect
                if (signal.total > 0 && signal.lastVisible >= signal.total - 2 &&
                    signal.oldestMsgId != 0L
                ) {
                    viewModel.send(ChatRoomUiIntent.LoadMore(roomId, signal.oldestMsgId, accountUid))
                }
            }
    }

    val resendDialogState = rememberDialogState()
    ConfirmDialog(
        dialogState = resendDialogState,
        onConfirm = {
            val target = resendTarget
            val acc = account
            if (target != null && acc != null && canSend() && target.senderUid == accountUid) {
                viewModel.send(
                    ChatRoomUiIntent.Resend(
                        roomId = roomId,
                        failedMsgId = target.msgId,
                        text = target.text,
                        forumId = fid,
                        bduss = acc.bduss,
                        selfName = acc.nameShow ?: acc.name,
                        selfPortrait = acc.portrait,
                        selfUid = acc.uid.toLongOrNull() ?: 0L,
                        cuidGalaxy2 = CuidUtils.getNewCuid(),
                        mentions = target.mentions,
                        robotSkill = target.robotSkill,
                        cloudMeme = target.cloudMeme,
                        photoUri = target.localPhotoUri?.takeIf { target.cloudMeme?.uploadedImageUrl == null }
                            ?.let(android.net.Uri::parse),
                    )
                )
            }
            resendTarget = null
        },
        onCancel = { resendTarget = null },
        confirmText = stringResource(id = R.string.btn_resend),
        cancelText = stringResource(id = R.string.button_cancel),
    ) {
        Column {
            val retryWarning = resendTarget?.sendError ?: if (
                resendTarget?.sendState == com.huanchengfly.tieba.post.api.models.chat.SendState.UNKNOWN
            ) UNCONFIRMED_SEND_MESSAGE else null
            retryWarning?.let { Text(it, color = MaterialTheme.colors.error) }
            if (resendTarget?.localPhotoUri != null && resendTarget?.cloudMeme?.uploadedImageUrl == null) {
                Text("若图片授权已失效，请取消重发并重新选图")
            }
            Text(text = stringResource(id = R.string.tip_resend_message))
        }
    }

    if (picker != null) {
        ChatRecipientPicker(
            robotMode = picker == "robot",
            candidates = mentionCandidates,
            robots = robots,
            loading = isLoadingRobots,
            error = robotError,
            onReload = { viewModel.send(ChatRoomUiIntent.LoadRobots(roomId)) },
            onDismiss = { picker = null },
            onMention = { user ->
                insertMention(user)
                picker = null
            },
            onCommand = { robot, type, name, alias ->
                val command = alias.ifBlank { name }.trim()
                quote = null
                insertMention(robot.user, "$command ")
                robotSkill = type
                robotTargetUk = robot.user.baiduUk
                robotCommandName = command
                picker = null
            },
        )
    }

    ProvideNavigator(navigator = navigator) {
        MyScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                Toolbar(
                    title = {
                        Text(
                            text = roomName.ifBlank { stringResource(id = R.string.title_chat_rooms) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        ChatMuteButton(accountUid, "group", roomId)
                        if (account != null) IconButton(onClick = { picker = "mention" }) {
                            Icon(Icons.Outlined.AlternateEmail, "提及群成员")
                        }
                    },
                    navigationIcon = { BackNavigationIcon { navigator.navigateUp() } },
                )
            },
            bottomBar = {
                if (account != null) {
                    Column {
                        ChatComposer(
                            value = input,
                            enabled = composerEnabled,
                            submitting = pendingDraftId != null,
                            quote = quote,
                            onCancelQuote = { quote = null },
                            onValueChange = { value ->
                                val insertedAt = value.composition == null &&
                                    value.text.length > input.text.length &&
                                    value.selection.collapsed && value.selection.start > 0 &&
                                    value.text[value.selection.start - 1] == '@'
                                updateInput(value)
                                if (insertedAt) picker = "mention"
                            },
                            onSend = {
                                val text = withReply(quote, input.text.trim())
                                if (text.isNotEmpty() && canSend() && pendingDraftId == null) {
                                    val draftId = java.util.UUID.randomUUID().toString()
                                    pendingDraftId = draftId
                                    pendingDraftText = input.text
                                    pendingQuote = quote
                                    viewModel.send(
                                        ChatRoomUiIntent.Send(
                                            roomId = roomId,
                                            text = text,
                                            forumId = fid,
                                            bduss = account.bduss,
                                            selfName = account.nameShow ?: account.name,
                                            selfPortrait = account.portrait,
                                            selfUid = account.uid.toLongOrNull() ?: 0L,
                                            cuidGalaxy2 = CuidUtils.getNewCuid(),
                                            mentions = if (robotSkill != null) {
                                                mentions.sortedBy { it.baiduUk != robotTargetUk }
                                            } else mentions,
                                            robotSkill = robotSkill,
                                            draftId = draftId,
                                            sessionToken = chatState.sessionToken,
                                        )
                                    )
                                }
                            },
                            showEmoticonPanel = showEmoticonPanel,
                            onToggleEmoticonPanel = { showEmoticonPanel = !showEmoticonPanel },
                            onDismissEmoticonPanel = { showEmoticonPanel = false },
                            onPhotoClick = {
                                if (canSend()) {
                                    photoSession = viewModel.uiState.value.sessionToken
                                    photoRoom = roomId
                                    photoAccount = accountUid
                                    pickPhoto()
                                }
                            },
                            onMentionClick = { picker = "mention" },
                            onRobotClick = { picker = "robot" },
                            onCloudMemeClick = { meme ->
                                if (canSend()) viewModel.send(ChatRoomUiIntent.Send(
                                    roomId = roomId,
                                    text = "",
                                    forumId = fid,
                                    bduss = account.bduss,
                                    selfName = account.nameShow ?: account.name,
                                    selfPortrait = account.portrait,
                                    selfUid = account.uid.toLongOrNull() ?: 0L,
                                    cuidGalaxy2 = CuidUtils.getNewCuid(),
                                    cloudMeme = meme,
                                    sessionToken = chatState.sessionToken,
                                ))
                            },
                            robotCommandName = robotCommandName.takeIf { robotSkill != null },
                            onCancelRobotCommand = {
                                robotSkill = null
                                robotTargetUk = null
                                robotCommandName = ""
                            },
                            onEmoticonClick = { emoticon: Emoticon ->
                                val insertion = "#(${emoticon.name})"
                                val start = input.selection.min
                                updateInput(TextFieldValue(
                                    input.text.replaceRange(start, input.selection.max, insertion),
                                    TextRange(start + insertion.length),
                                ))
                            },
                        )
                    }
                }
            },
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                MyLazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = ChatListContentPadding,
                    state = listState,
                    reverseLayout = true,
                ) {
                    itemsIndexed(
                        items = reversedMessages,
                        key = { _, item -> "${item.echoForPendingId ?: item.msgId}_${item.senderUid}" },
                    ) { index, message ->
                        val older = reversedMessages.getOrNull(index + 1)
                        ChatMessageRow(
                            onReply = { excerpt ->
                                val author = if (message.isSelf) account?.nameShow.orEmpty().ifBlank { account?.name.orEmpty() }
                                    else message.senderName
                                quote = replyPreview(author, excerpt)
                                robotSkill = null
                                robotTargetUk = null
                                robotCommandName = ""
                                showEmoticonPanel = false
                            },
                            previousTime = older?.msgTime,
                            sameSender = older != null && older.isSelf == message.isSelf &&
                                (message.isSelf || message.senderUid > 0 && older.senderUid == message.senderUid),
                            showSenderName = true,
                            text = message.text,
                            isSelf = message.isSelf,
                            senderName = message.senderName,
                            avatarUrl = message.senderPortrait,
                            msgTime = message.displayTime,
                            sendState = message.sendState,
                            transportAccepted = message.transportAccepted,
                            images = message.images,
                            semantics = message.semantics,
                            voiceUrl = message.voiceUrl,
                            voiceDurationMs = message.voiceDurationMs,
                            onRetryClick = {
                                resendTarget = message
                                resendDialogState.show()
                            },
                            onAvatarClick = {
                                if (message.senderUid > 0L) {
                                    navigateToUserProfile(navigator, message.senderUid)
                                }
                            },
                            onAvatarLongClick = {
                                if (message.senderBaiduUk.isNotBlank() && message.senderName.isNotBlank()) {
                                    insertMention(ChatMention(
                                        message.senderUid, message.senderBaiduUk,
                                        message.senderName, message.senderPortrait,
                                    ))
                                } else {
                                    Toast.makeText(context, "缺少成员身份信息，暂时无法艾特", Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }

                LatestMessagesButton(listState, jumpToLatest)
                if (isLoadingMore) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .size(24.dp),
                        color = ExtendedTheme.colors.primary,
                    )
                }

                when {
                    isLoading && messages.isEmpty() -> CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = ExtendedTheme.colors.primary,
                    )

                    !isLoading && messages.isEmpty() -> Text(
                        text = stringResource(id = R.string.tip_chat_room_empty),
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.body2,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

private val ChatMentionsSaver = listSaver<List<ChatMention>, String>(
    save = { mentions ->
        mentions.flatMap { listOf(it.uid.toString(), it.baiduUk, it.name, it.portrait) }
    },
    restore = { values ->
        values.chunked(4).map { ChatMention(it[0].toLong(), it[1], it[2], it[3]) }
    },
)

@Composable
private fun ChatRecipientPicker(
    robotMode: Boolean,
    candidates: List<ChatMention>,
    robots: List<ChatRobot>,
    loading: Boolean,
    error: String?,
    onReload: () -> Unit,
    onDismiss: () -> Unit,
    onMention: (ChatMention) -> Unit,
    onCommand: (ChatRobot, Int, String, String) -> Unit,
) {
    var selectedUk by remember { mutableStateOf<String?>(null) }
    val selected = robots.firstOrNull { it.user.baiduUk == selectedUk }
    val showSkills = robotMode || selected != null
    var query by remember(selectedUk) { mutableStateOf("") }
    if (LocalWear.current) {
        WearOverlay(onDismiss) {
            WearList {
                if (loading) item { WearSection("正在加载…") }
                if (error != null) item { WearAction("重试", detail = error, onClick = onReload) }
                if (showSkills) {
                    if (selected != null) {
                        item { WearAction("仅提及 ${selected.user.name}") { onMention(selected.user) } }
                        item { WearAction("返回成员列表") { selectedUk = null } }
                    }
                    val available = robots.filter { selected == null || selected == it }
                    if (!loading && available.none { it.skills.isNotEmpty() }) item { WearSection("暂无机器人命令") }
                    available.forEach { bot ->
                        item { WearSection(bot.user.name) }
                        val skills = bot.skills.filter { it.name.isNotBlank() || it.alias.isNotBlank() }
                        items(skills.size) { index ->
                            val skill = skills[index]
                            WearAction(skill.name.ifBlank { skill.alias }, detail = skill.description.ifBlank { null }) {
                                onCommand(bot, skill.type, skill.name, skill.alias)
                            }
                        }
                    }
                } else {
                    if (!loading && candidates.isEmpty()) item { WearSection("暂无可提及成员") }
                    items(candidates.size) { index ->
                        val user = candidates[index]
                        val robot = robots.firstOrNull { it.user.baiduUk == user.baiduUk && it.skills.isNotEmpty() }
                        WearAction("@${user.name}", detail = if (robot != null) "选择机器人命令" else null) {
                            if (robot != null) selectedUk = robot.user.baiduUk else onMention(user)
                        }
                    }
                }
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(selected?.user?.name ?: if (robotMode) "机器人命令" else "选择艾特对象", maxLines = 1) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (showSkills) "搜索机器人或技能" else "搜索昵称", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("正在加载机器人…", Modifier.padding(start = 8.dp))
                    }
                }
                if (error != null) {
                    Text("机器人加载失败：$error", color = MaterialTheme.colors.error)
                    TextButton(onClick = onReload) { Text("重试") }
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                    if (showSkills) {
                        if (selected != null) {
                            item {
                                TextButton(onClick = { onMention(selected.user) }) { Text("仅艾特，不执行命令") }
                            }
                        }
                        if (robots.isEmpty() && !loading && error == null) {
                            item { Text("该群未提供机器人技能") }
                        }
                        robots.filter { selected == null || it == selected }.forEach { robot ->
                            val skills = robot.skills.filter { it.name.isNotBlank() || it.alias.isNotBlank() }.filter {
                                robot.user.name.contains(query, true) || it.name.contains(query, true) ||
                                    it.alias.contains(query, true)
                            }
                            if (skills.isNotEmpty()) {
                                if (selected == null) item { Text(robot.user.name, style = MaterialTheme.typography.subtitle2) }
                                items(skills) { skill ->
                                    Column(
                                        Modifier.fillMaxWidth().clickable {
                                            onCommand(robot, skill.type, skill.name, skill.alias)
                                        }.padding(vertical = 10.dp),
                                    ) {
                                        Text(skill.name.ifBlank { skill.alias })
                                        if (skill.description.isNotBlank()) {
                                            Text(skill.description, style = MaterialTheme.typography.caption)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val users = candidates.filter { it.name.contains(query, true) }
                        if (users.isEmpty()) item { Text("未找到对象，请先加载相关聊天记录") }
                        items(users, key = { it.baiduUk }) { user ->
                            Text(
                                "@${user.name}" + if (robots.any { it.user.baiduUk == user.baiduUk && it.skills.isNotEmpty() }) "  ·  机器人命令 ›" else "",
                                Modifier.fillMaxWidth().clickable {
                                    val bot = robots.firstOrNull { it.user.baiduUk == user.baiduUk && it.skills.isNotEmpty() }
                                    if (bot == null) onMention(user) else selectedUk = bot.user.baiduUk
                                }
                                    .padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (selected != null) selectedUk = null else onDismiss() }) {
                Text(if (selected != null) "返回" else "关闭")
            }
        },
    )
}

internal fun matchesRobotCommand(text: String, name: String, command: String): Boolean =
    command.isNotBlank() && Regex("@${Regex.escape(name)}\\s+${Regex.escape(command)}(?=\\s|$)")
        .containsMatchIn(text)
