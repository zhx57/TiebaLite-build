package com.huanchengfly.tieba.post.api.models.protos

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withAnnotation
import androidx.compose.ui.text.withStyle
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.MemeContentRender
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.common.TextContentRender.Companion.appendText
import com.huanchengfly.tieba.post.ui.common.TextContentRender
import com.huanchengfly.tieba.post.ui.common.VideoContentRender
import com.huanchengfly.tieba.post.ui.common.VoiceContentRender
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.page.thread.SubPostItemData
import com.huanchengfly.tieba.post.ui.utils.getPhotoViewData
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.EmoticonUtil.emoticonString
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

val List<Abstract>.abstractText: String
    get() = joinToString(separator = "") {
        when (it.type) {
            0 -> it.text.replace(Regex(" {2,}"), " ")
            4 -> it.text

            else -> ""
        }
    }

@OptIn(ExperimentalTextApi::class)
val ThreadInfo.abstractText: String
    get() = richAbstract.joinToString(separator = "") {
        when (it.type) {
            0,40 -> it.text.replace(Regex(" {2,}"), " ")
            2 -> {
                EmoticonManager.registerEmoticon(it.text, it.c)
                "#(${it.c})"
            }
            else -> ""
        }
    }

val PostInfoList.abstractText: String
    get() = rich_abstract.joinToString(separator = "") {
        when (it.type) {
            0 -> it.text.replace(Regex(" {2,}"), " ")
            2 -> {
                EmoticonManager.registerEmoticon(it.text, it.c)
                "#(${it.c})"
            }

            else -> ""
        }
    }

val ThreadInfo.hasAgree: Int
    get() = agree?.hasAgree ?: 0
val ThreadInfo.hasAgreed: Boolean
    get() = hasAgree == 1
val ThreadInfo.hasAbstract: Boolean
    get() = richAbstract.any { (it.type == 0 && it.text.isNotBlank()) || it.type == 2 }

fun ThreadInfo.updateAgreeStatus(
    hasAgree: Int
) = if (agree != null) {
    if (hasAgree != agree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agreeNum = agreeNum + 1,
                agree = agree.copy(
                    agreeNum = agree.agreeNum + 1,
                    diffAgreeNum = agree.diffAgreeNum + 1,
                    hasAgree = 1
                )
            )
        } else {
            copy(
                agreeNum = agreeNum - 1,
                agree = agree.copy(
                    agreeNum = agree.agreeNum - 1,
                    diffAgreeNum = agree.diffAgreeNum - 1,
                    hasAgree = 0
                )
            )
        }
    } else {
        this
    }
} else {
    copy(
        agreeNum = if (hasAgree == 1) agreeNum + 1 else agreeNum - 1
    )
}

fun ThreadInfo.updateCollectStatus(
    newStatus: Int,
    markPostId: Long
) = if (collectStatus != newStatus) {
    this.copy(
        collectStatus = newStatus,
        collectMarkPid = markPostId.toString()
    )
} else {
    this
}

fun Post.updateAgreeStatus(
    hasAgree: Int
) = if (agree != null) {
    if (hasAgree != agree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agree = agree.copy(
                    agreeNum = agree.agreeNum + 1,
                    diffAgreeNum = agree.diffAgreeNum + 1,
                    hasAgree = 1
                )
            )
        } else {
            copy(
                agree = agree.copy(
                    agreeNum = agree.agreeNum - 1,
                    diffAgreeNum = agree.diffAgreeNum - 1,
                    hasAgree = 0
                )
            )
        }
    } else {
        this
    }
} else {
    this
}

fun SubPostList.updateAgreeStatus(
    hasAgree: Int
) = if (agree != null) {
    if (hasAgree != agree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agree = agree.copy(
                    agreeNum = agree.agreeNum + 1,
                    diffAgreeNum = agree.diffAgreeNum + 1,
                    hasAgree = 1
                )
            )
        } else {
            copy(
                agree = agree.copy(
                    agreeNum = agree.agreeNum - 1,
                    diffAgreeNum = agree.diffAgreeNum - 1,
                    hasAgree = 0
                )
            )
        }
    } else {
        this
    }
} else {
    this
}

fun PostInfoList.updateAgreeStatus(
    hasAgree: Int,
) = if (agree != null) {
    if (hasAgree != agree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agree = agree.copy(
                    agreeNum = agree.agreeNum + 1,
                    diffAgreeNum = agree.diffAgreeNum + 1,
                    hasAgree = 1
                ),
                agree_num = agree_num + 1
            )
        } else {
            copy(
                agree = agree.copy(
                    agreeNum = agree.agreeNum - 1,
                    diffAgreeNum = agree.diffAgreeNum - 1,
                    hasAgree = 0
                ),
                agree_num = agree_num - 1
            )
        }
    } else {
        this
    }
} else {
    this
}

private val PbContent.picUrl: String
    get() =
        ImageUtil.getUrl(
            App.INSTANCE,
            true,
            originSrc,
            bigCdnSrc,
            bigSrc,
            dynamic_,
            cdnSrc,
            cdnSrcActive,
            src
        )

val List<PbContent>.plainText: String
    get() = renders.joinToString("\n") { it.toString() }

@OptIn(ExperimentalTextApi::class)
val List<PbContent>.renders: ImmutableList<PbContentRender>
    get() {
        val renders = mutableListOf<PbContentRender>()

        forEach {
            val sticker = if (it.type != 20) it.toSticker() else null
            if (sticker != null) {
                renders.add(sticker)
                return@forEach
            }
            when (it.type) {
                0, 9, 27, 35, 40 -> {
                    renders.appendText(it.text)
                }

                1 -> {
                    val text = buildAnnotatedString {
                        appendInlineContent("link_icon", alternateText = "🔗")
                        withAnnotation(tag = "url", annotation = it.link) {
                            withStyle(
                                SpanStyle(
                                    color = Color(
                                        ThemeUtils.getColorByAttr(
                                            App.INSTANCE,
                                            R.attr.colorNewPrimary
                                        )
                                    )
                                )
                            ) {
                                append(it.text)
                            }
                        }
                    }
                    renders.appendText(text)
                }

                2 -> {
                    EmoticonManager.registerEmoticon(
                        it.text,
                        it.c
                    )
                    val emoticonText = "#(${it.c})".emoticonString
                    renders.appendText(emoticonText)
                }

                3 -> {
                    val (width, height) = it.mediaDimensions()
                    renders.add(
                        PicContentRender(
                            picUrl = it.picUrl,
                            originUrl = it.originSrc,
                            showOriginBtn = it.showOriginalBtn == 1,
                            originSize = it.originSize,
                            picId = ImageUtil.getPicId(it.originSrc),
                            width = width,
                            height = height
                        )
                    )
                }

                4 -> {
                    val text = buildAnnotatedString {
                        withAnnotation(tag = "user", annotation = "${it.uid}") {
                            withStyle(
                                SpanStyle(
                                    color = Color(
                                        ThemeUtils.getColorByAttr(
                                            App.INSTANCE,
                                            R.attr.colorNewPrimary
                                        )
                                    )
                                )
                            ) {
                                append(it.text)
                            }
                        }
                    }
                    renders.appendText(text)
                }

                5 -> {
                    if (it.src.isNotBlank()) {
                        val (width, height) = it.mediaDimensions()
                        renders.add(
                            VideoContentRender(
                                videoUrl = it.link,
                                picUrl = it.src,
                                webUrl = it.text,
                                width = width,
                                height = height
                            )
                        )
                    } else {
                        val text = buildAnnotatedString {
                            appendInlineContent("video_icon", alternateText = "🎥")
                            withAnnotation(tag = "url", annotation = it.text) {
                                withStyle(
                                    SpanStyle(
                                        color = Color(
                                            ThemeUtils.getColorByAttr(
                                                App.INSTANCE,
                                                R.attr.colorNewPrimary
                                            )
                                        )
                                    )
                                ) {
                                    append(App.INSTANCE.getString(R.string.tag_video))
                                    append(it.text)
                                }
                            }
                        }
                        renders.appendText(text)
                    }
                }

                10 -> {
                    if (it.voiceMD5.isBlank()) renders.appendText("[语音暂不可用]")
                    else renders.add(VoiceContentRender(it.voiceMD5.trim(), it.duringTime))
                }

                20 -> {
                    renders.add(it.toType20Render())
                }
            }
        }

        return renders.toImmutableList()
    }

private fun PbContent.mediaDimensions(): Pair<Int, Int> {
    val dimensions = bsize.split(',')
    return (dimensions.getOrNull(0)?.trim()?.toIntOrNull()?.takeIf { it > 0 } ?: width) to
        (dimensions.getOrNull(1)?.trim()?.toIntOrNull()?.takeIf { it > 0 } ?: height)
}

private fun PbContent.mediaUrl() = dynamic_.ifBlank { src }.ifBlank { originSrc }
    .ifBlank { bigCdnSrc }.ifBlank { bigSrc }.ifBlank { cdnSrc }.ifBlank { cdnSrcActive }

private fun PbContent.toSticker(): MemeContentRender? {
    val meme = memeInfo ?: return null
    val url = meme.picUrl.ifBlank { meme.thumbnail }.ifBlank { mediaUrl() }.trim()
    if (url.isEmpty()) return null
    return MemeContentRender(meme.picId.toULong().toString(),
        if (url.startsWith("//")) "https:$url" else url, meme.width, meme.height)
}

internal fun PbContent.toType20Render(): PbContentRender {
    toSticker()?.let { return it }
    val (width, height) = mediaDimensions()
    val imageUrl = mediaUrl()
    if (imageUrl.isBlank()) return TextContentRender("[贴纸暂不可用]")
    return PicContentRender(
        picUrl = imageUrl,
        originUrl = originSrc.ifBlank { imageUrl },
        showOriginBtn = showOriginalBtn == 1,
        originSize = originSize,
        picId = ImageUtil.getPicId(imageUrl),
        width = width,
        height = height,
    )
}

val Post.contentRenders: ImmutableList<PbContentRender>
    get() {
        val renders = content.renders

        return renders.map {
            if (it is PicContentRender) {
                it.copy(
                    photoViewData = getPhotoViewData(
                        this,
                        it.picId,
                        it.picUrl,
                        it.originUrl,
                        it.showOriginBtn,
                        it.originSize
                    )
                )
            } else it
        }.toImmutableList()
    }

val SubPostList.contentRenders: ImmutableList<PbContentRender>
    get() {
        val renders = content.renders
        val pics = renders.filterIsInstance<PicContentRender>()
        if (pics.isEmpty()) return renders
        val picItems = pics.mapIndexed { index, pic ->
            PicItem(
                picId = pic.picId,
                picIndex = index + 1,
                url = pic.picUrl,
                originUrl = pic.originUrl,
                showOriginBtn = pic.showOriginBtn,
                originSize = pic.originSize,
                postId = id,
            )
        }
        var picIndex = 0
        return renders.map {
            if (it is PicContentRender) {
                it.copy(
                    photoViewData = PhotoViewData(
                        picItems = picItems,
                        index = picIndex++
                    )
                )
            } else it
        }.toImmutableList()
    }

val User.bawuType: String?
    get() = if (is_bawu == 1) {
        if (bawu_type == "manager") "吧主" else "小吧主"
    } else null

val Post.subPostContents: ImmutableList<AnnotatedString>
    get() = sub_post_list?.sub_post_list?.map { it.getContentText(origin_thread_info?.author?.id) }
        ?.toImmutableList()
        ?: persistentListOf()

val Post.subPosts: ImmutableList<SubPostItemData>
    get() = sub_post_list?.sub_post_list?.map {
        val renders = it.content.renders
        val hasMedia = renders.any { render -> render !is TextContentRender }
        SubPostItemData(
            it.wrapImmutable(),
            it.getContentText(origin_thread_info?.author?.id, if (hasMedia) emptyList() else renders),
            mediaContent = if (hasMedia) renders else persistentListOf(),
        )
    }?.toImmutableList() ?: persistentListOf()

@OptIn(ExperimentalTextApi::class)
fun SubPostList.getContentText(threadAuthorId: Long? = null, parts: List<PbContentRender> = content.renders): AnnotatedString {
    val context = App.INSTANCE
    val accentColor = Color(ThemeUtils.getColorByAttr(context, R.attr.colorNewPrimary))

    val userNameString = buildAnnotatedString {
        withAnnotation("user", "${author?.id}") {
            withStyle(
                SpanStyle(
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append(
                    StringUtil.getUsernameAnnotatedString(
                        context,
                        author?.name ?: "",
                        author?.nameShow
                    )
                )
            }
            if (author?.id == threadAuthorId) {
                appendInlineContent("Lz")
            }
            append(": ")
        }
    }

    return parts.fold(userNameString) { result, part -> result + part.toAnnotationString() }
}
