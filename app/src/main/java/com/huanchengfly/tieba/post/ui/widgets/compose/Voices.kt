package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.huanchengfly.tieba.post.ui.widgets.VoicePlayerView

@Composable
fun VoicePlayer(
    url: String,
    duration: Int,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier) {
        val mini = maxWidth < 200.dp
        key(url) {
            AndroidView(
                factory = { VoicePlayerView(it) },
                onReset = null,
                onRelease = { it.detachPlayer() },
                update = {
                    it.url = url
                    if (it.isMini != mini) it.isMini = mini
                    if (it.duration != duration) it.duration = duration
                }
            )
        }
    }
}
