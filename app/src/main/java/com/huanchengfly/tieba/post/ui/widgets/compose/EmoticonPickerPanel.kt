package com.huanchengfly.tieba.post.ui.widgets.compose

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.components.uploadChatPhoto
import com.huanchengfly.tieba.post.api.models.chat.ChatCloudMeme
import com.huanchengfly.tieba.post.repository.CloudMeme
import com.huanchengfly.tieba.post.repository.CloudMemeRepository
import com.huanchengfly.tieba.post.repository.CloudMemeSession
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.Emoticon
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.rememberChatImagePicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height

/** 基础表情插入输入框，云表情由聊天页通过图片消息发送。 */
@Composable
fun EmoticonPickerPanel(
    modifier: Modifier = Modifier,
    onEmoticonClick: (Emoticon) -> Unit,
    onCloudMemeClick: ((ChatCloudMeme) -> Unit)? = null,
) = EmoticonPickerContent(modifier, onEmoticonClick, onCloudMemeClick, chatMode = true)

@Composable
internal fun ReplyEmoticonPickerPanel(
    modifier: Modifier = Modifier,
    onEmoticonClick: (Emoticon) -> Unit,
    onCloudMemeClick: ((CloudMeme) -> Unit)?,
) = EmoticonPickerContent(modifier, onEmoticonClick, onReplyMemeClick = onCloudMemeClick)

@Composable
private fun EmoticonPickerContent(
    modifier: Modifier,
    onEmoticonClick: (Emoticon) -> Unit,
    onCloudMemeClick: ((ChatCloudMeme) -> Unit)? = null,
    chatMode: Boolean = false,
    onReplyMemeClick: ((CloudMeme) -> Unit)? = null,
) {
    val context = LocalContext.current
    val emoticons = remember {
        EmoticonManager.getAllEmoticon().filter { it.name.isNotEmpty() }
    }
    var category by remember { mutableStateOf(0) }
    val watch = com.huanchengfly.tieba.post.ui.wear.LocalWear.current
    val account = LocalAccount.current
    val uid = account?.uid.orEmpty()
    val bduss = account?.bduss.orEmpty()
    val scope = rememberCoroutineScope()
    var uploadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var pickingUpload by remember { mutableStateOf(false) }
    var pickerAccount by remember { mutableStateOf<Pair<String, String>?>(null) }
    val currentAccount by androidx.compose.runtime.rememberUpdatedState(uid to bduss)
    val collectionVersion = remember(uid, bduss) { mutableStateOf(0) }
    DisposableEffect(uid, bduss) {
        onDispose {
            uploadJob?.cancel()
            uploadJob = null
        }
    }
    val pickUpload = if (chatMode) rememberChatImagePicker { result ->
        pickingUpload = false
        val selectedAccount = pickerAccount
        pickerAccount = null
        result?.takeIf {
            selectedAccount == currentAccount && uid.isNotBlank() && bduss.isNotBlank() && uploadJob == null
        }?.let { uri ->
            uploadJob = scope.launch {
                try {
                    val meme = uploadChatPhoto(uri)
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    if (currentAccount != selectedAccount) return@launch
                    val cache = CloudMemeRepository.cache(context.applicationContext.filesDir)
                    val picId = meme.officialPicId ?: error("上传响应缺少官方 pic_id")
                    cache.addCollected(uid, bduss, picId)
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    if (currentAccount != selectedAccount) return@launch
                    collectionVersion.value++
                    Toast.makeText(context, "已上传并加入云收藏", Toast.LENGTH_SHORT).show()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    if (currentAccount == selectedAccount) {
                        val message = if (error is SecurityException || error is java.io.FileNotFoundException) {
                            "无法读取图片，授权可能已失效，请重新选图"
                        } else {
                            error.message ?: "上传收藏失败"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    if (uploadJob === kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]) {
                        uploadJob = null
                    }
                }
            }
        }
    } else null

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceEvenly) {
            val categories = when {
                chatMode -> listOf("基础", "云收藏", "云 DIY")
                onReplyMemeClick != null -> listOf("基础", "云收藏", "云 DIY", "表情包")
                else -> listOf("基础")
            }
            categories.forEachIndexed { index, title ->
                TextButton(onClick = { category = index }, modifier = Modifier.height(if (watch) 32.dp else 40.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text(title, color = if (category == index) ExtendedTheme.colors.primary else ExtendedTheme.colors.text)
                }
            }
        }
        key(uid, bduss) {
            val scope = rememberCoroutineScope()
            val cache = remember { CloudMemeRepository.cache(context.applicationContext.filesDir) }
            val session = remember {
                CloudMemeSession(
                    scope = scope,
                    cached = { cache.cached(uid) },
                    requiresMetadata = !chatMode,
                    load = { cache.load(uid, bduss, force = true) },
                )
            }
            DisposableEffect(session) { onDispose { session.close() } }
            val state by session.state.collectAsState()
            var refreshedCollectionVersion by remember { mutableStateOf(0) }
            LaunchedEffect(collectionVersion.value, state.loading) {
                if (collectionVersion.value > refreshedCollectionVersion && !state.loading) {
                    refreshedCollectionVersion = collectionVersion.value
                    session.refresh()
                }
            }
            LaunchedEffect(category) {
                if (category != 0 && uid.isNotBlank() && bduss.isNotBlank() &&
                    state.lists == null && state.error == null && !state.loading
                ) {
                    session.open()
                }
            }
            if (category == 0) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(48.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    items(emoticons) { emoticon ->
                        Image(
                            painter = rememberDrawablePainter(
                                drawable = EmoticonManager.getEmoticonDrawable(context, emoticon.id)
                            ),
                            contentDescription = stringResource(id = R.string.emoticon, emoticon.name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(48.dp)
                                .clickable { onEmoticonClick(emoticon) }.padding(8.dp),
                        )
                    }
                }
            } else if (uid.isBlank() || bduss.isBlank()) {
                Text("登录后可查看当前账号的云表情", color = ExtendedTheme.colors.textSecondary,
                    modifier = Modifier.padding(12.dp))
            } else {
                if (!watch || state.error != null || category == 1 && pickUpload != null) Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    if (chatMode && onCloudMemeClick == null) Text(
                        text = when {
                            !chatMode -> "点击表情插入正文"
                            onCloudMemeClick != null -> "点击表情发送；上传收藏使用下方按钮"
                            else -> "当前会话暂不支持云表情发送"
                        },
                        color = ExtendedTheme.colors.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(if (watch) 32.dp else 40.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                    if (pickUpload != null && category == 1) {
                        TextButton(
                            onClick = {
                                if (uploadJob != null) {
                                    uploadJob?.cancel()
                                } else {
                                    pickerAccount = currentAccount
                                    pickingUpload = true
                                    pickUpload()
                                }
                            },
                            enabled = !pickingUpload,
                        ) {
                            Text(if (uploadJob != null) "取消上传" else if (pickingUpload) "选择中…" else "上传收藏", color = ExtendedTheme.colors.primary)
                        }
                    }
                    TextButton(onClick = session::refresh, enabled = !state.loading) {
                        Text(if (state.loading) "加载中…" else "刷新", color = ExtendedTheme.colors.primary)
                    }
                    }
                    if (uploadJob != null) Text("正在上传并收藏…", color = ExtendedTheme.colors.textSecondary, fontSize = 12.sp)
                }
                state.error?.let { error ->
                    Text(
                        text = if (state.lists != null) "未更新，保留上次内容。$error" else error,
                        color = ExtendedTheme.colors.textSecondary,
                        fontSize = 12.sp, maxLines = if (state.lists != null) 1 else 3,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                val memes = state.lists?.let { if (category == 1) it.collected else it.diy }
                if (category == 3) {
                    ReplyMemePackageList(
                        uid = uid,
                        bduss = bduss,
                        packageIds = state.lists?.packageIds.orEmpty(),
                        onSelect = onReplyMemeClick,
                    )
                } else {
                    if (memes != null && memes.isEmpty()) {
                        Text(if (category == 1) "当前账号暂无云收藏" else "当前账号暂无云 DIY 表情",
                            color = ExtendedTheme.colors.textSecondary, modifier = Modifier.padding(12.dp))
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(if (watch) 48.dp else 72.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) {
                        items(memes.orEmpty().distinctBy { it.id }, key = { it.id }) { meme ->
                            NetworkImage(
                                imageUri = meme.displayUrl,
                                contentDescription = "云表情 ${meme.id}",
                                contentScale = ContentScale.Fit,
                                skipNetworkCheck = true,
                                modifier = Modifier.aspectRatio(1f).padding(8.dp)
                                    .background(ExtendedTheme.colors.background)
                                    .clickable(enabled = onCloudMemeClick != null || onReplyMemeClick != null) {
                                        if (onReplyMemeClick != null) {
                                            val active = com.huanchengfly.tieba.post.utils.AccountUtil.currentAccount
                                            if (active?.uid != uid || active?.bduss != bduss) return@clickable
                                            if (!state.loading && meme.replyIdPart == null) session.refresh()
                                            onReplyMemeClick(meme)
                                            return@clickable
                                        }
                                        val selected = runCatching { ChatCloudMeme(meme.id, meme.imageUrl) }.getOrNull()
                                        if (selected == null) {
                                            Toast.makeText(context, "此表情缺少有效原图地址，请刷新后重试", Toast.LENGTH_SHORT).show()
                                        } else {
                                            onCloudMemeClick?.invoke(selected)
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 回帖表情包分类：先列出账号的包，点开后再展示包内贴纸。
 * 包内条目由官方 download 接口单独拉取，不能复用聊天那份扁平收藏。
 */
@Composable
private fun ReplyMemePackageList(
    uid: String,
    bduss: String,
    packageIds: List<String>,
    onSelect: ((CloudMeme) -> Unit)?,
) {
    if (packageIds.isEmpty()) {
        Text(
            "当前账号没有可用的回帖表情包",
            color = ExtendedTheme.colors.textSecondary,
            modifier = Modifier.padding(12.dp),
        )
        return
    }
    var selectedPackageId by remember(packageIds) { mutableStateOf<String?>(null) }
    var packageDetail by remember(packageIds) {
        mutableStateOf<com.huanchengfly.tieba.post.repository.CloudMemePackage?>(null)
    }
    var loading by remember(packageIds) { mutableStateOf(false) }
    var error by remember(packageIds) { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedPackageId, bduss) {
        val id = selectedPackageId ?: return@LaunchedEffect
        loading = true
        error = null
        packageDetail = null
        try {
            packageDetail = com.huanchengfly.tieba.post.repository.CloudMemeRepository.loadPackage(bduss, id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: "表情包加载失败"
        } finally {
            loading = false
        }
    }

    val current = packageDetail
    if (selectedPackageId != null && (loading || current != null || error != null)) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectedPackageId = null; packageDetail = null; error = null }) {
                    Text("返回", color = ExtendedTheme.colors.primary)
                }
                Text(
                    current?.name?.takeIf { it.isNotBlank() } ?: "表情包", maxLines = 1,
                    color = ExtendedTheme.colors.text,
                    modifier = Modifier.weight(1f),
                )
            }
            when {
                loading -> Text("加载中…", color = ExtendedTheme.colors.textSecondary, modifier = Modifier.padding(12.dp))
                error != null -> Text(error!!, color = ExtendedTheme.colors.textSecondary, modifier = Modifier.padding(12.dp))
                current != null -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(if (com.huanchengfly.tieba.post.ui.wear.LocalWear.current) 48.dp else 72.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    items(current.memes.distinctBy { it.id }, key = { it.id }) { meme ->
                        NetworkImage(
                            imageUri = meme.displayUrl,
                            contentDescription = "表情包贴纸 ${meme.id}",
                            contentScale = ContentScale.Fit,
                            skipNetworkCheck = true,
                            modifier = Modifier.aspectRatio(1f).padding(8.dp)
                                .background(ExtendedTheme.colors.background)
                                .clickable(enabled = onSelect != null) {
                                    val active = com.huanchengfly.tieba.post.utils.AccountUtil.currentAccount
                                    if (active?.uid != uid || active?.bduss != bduss) return@clickable
                                    onSelect?.invoke(meme)
                                },
                        )
                    }
                }
            }
        }
        return
    }

    Column(Modifier.fillMaxWidth()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(88.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            items(packageIds, key = { it }) { id ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(8.dp).clickable { selectedPackageId = id },
                ) {
                    Text("表情包", color = ExtendedTheme.colors.textSecondary, fontSize = 12.sp)
                    Text("#$id", color = ExtendedTheme.colors.text, fontSize = 12.sp)
                }
            }
        }
    }
}
