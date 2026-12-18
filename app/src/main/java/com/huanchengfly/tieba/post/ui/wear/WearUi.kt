package com.huanchengfly.tieba.post.ui.wear

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

val LocalWear = staticCompositionLocalOf { false }
val LocalSwitchWear = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun WearRoot(content: @Composable () -> Unit) {
    val config = LocalConfiguration.current
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("interface", 0) }
    val automatic = config.isScreenRound || config.screenWidthDp <= 320 ||
        (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_WATCH
    var wear by remember(automatic) { mutableStateOf(prefs.getBoolean("wear", automatic)) }
    val switch: () -> Unit = {
        wear = !wear
        prefs.edit().putBoolean("wear", wear).apply()
    }
    CompositionLocalProvider(LocalWear provides wear, LocalSwitchWear provides switch) {
        if (wear) {
            MaterialTheme {
                AppScaffold(modifier = Modifier.background(Color.Black), timeText = {}) {
                    content()
                }
            }
        } else content()
    }
}

@Composable
fun WearList(
    modifier: Modifier = Modifier,
    content: TransformingLazyColumnScope.() -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = state, modifier = modifier.fillMaxSize()) { padding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = padding,
            content = content,
        )
    }
}

@Composable
fun TransformingLazyColumnItemScope.WearAction(
    title: String,
    icon: ImageVector? = null,
    detail: String? = null,
    onClick: () -> Unit,
) {
    val spec = rememberTransformationSpec()
    FilledTonalButton(
        modifier = Modifier.fillMaxWidth()
            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
            .transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
        onClick = onClick,
        label = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        secondaryLabel = if (detail == null) null else ({ Text(detail, maxLines = 1, overflow = TextOverflow.Ellipsis) }),
        icon = if (icon == null) null else ({ Icon(icon, contentDescription = null) }),
    )
}

@Composable
fun WearSection(title: String) {
    ListHeader(Modifier.fillMaxWidth()) { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
fun WearSections(titles: List<String>, initial: Int = 0, page: @Composable (Int) -> Unit) {
    var selected by rememberSaveable(titles) { mutableStateOf<Int?>(null) }
    val active = selected
    if (active == null || active !in titles.indices) {
        WearList {
            items(titles.size) { offset ->
                val index = (initial + offset) % titles.size
                WearAction(titles[index]) { selected = index }
            }
        }
    } else {
        androidx.activity.compose.BackHandler { selected = null }
        page(active)
    }
}

@Composable
fun WearOverlay(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val round = LocalConfiguration.current.isScreenRound
        Column(
            Modifier.fillMaxSize().background(Color.Black)
                .padding(horizontal = if (round) 12.dp else 4.dp, vertical = if (round) 14.dp else 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.weight(1f).fillMaxWidth(), content = content)
            androidx.wear.compose.material3.CompactButton(onClick = onClose) { Text("完成") }
        }
    }
}

@Composable
fun watchPadding(base: PaddingValues): PaddingValues {
    if (!LocalWear.current) return base
    val round = LocalConfiguration.current.isScreenRound
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    val side = if (round) 10.dp else 4.dp
    val edge = if (round) 26.dp else 8.dp
    return PaddingValues(
        start = base.calculateLeftPadding(direction) + side,
        top = base.calculateTopPadding() + edge,
        end = base.calculateRightPadding(direction) + side,
        bottom = base.calculateBottomPadding() + edge,
    )
}
