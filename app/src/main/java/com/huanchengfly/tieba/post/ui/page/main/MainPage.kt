package com.huanchengfly.tieba.post.ui.page.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import com.huanchengfly.tieba.post.ui.wear.*
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import com.huanchengfly.tieba.post.arch.hiltViewModel
import com.huanchengfly.tieba.post.ui.page.chat.ConversationsPage
import com.huanchengfly.tieba.post.ui.page.chat.ConversationsViewModel
import com.huanchengfly.tieba.post.repository.alertCount
import com.huanchengfly.tieba.post.repository.rememberMutedChats
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.LocalDevicePosture
import com.huanchengfly.tieba.post.LocalNotificationCountFlow
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowHeightSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.main.explore.ExplorePage
import com.huanchengfly.tieba.post.ui.page.main.home.HomePage
import com.huanchengfly.tieba.post.ui.page.main.home.HomeUiIntent
import com.huanchengfly.tieba.post.ui.page.main.home.HomeViewModel
import com.huanchengfly.tieba.post.ui.page.main.notifications.NotificationsPage
import com.huanchengfly.tieba.post.ui.page.main.user.UserPage
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.MainNavigationContentPosition
import com.huanchengfly.tieba.post.ui.utils.MainNavigationType
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootNavGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount

internal fun mapLegacyMainStartIndex(defaultStart: Int, hideExplore: Boolean): Int {
    val legacyIndex = defaultStart.coerceIn(0, 3)
    val expandedIndex = if (legacyIndex == 3) 4 else legacyIndex
    return if (hideExplore && expandedIndex > 0) expandedIndex - 1 else expandedIndex
}

internal fun mapMainIndexForExplore(index: Int, wasHidden: Boolean, hidden: Boolean): Int {
    val allIds = listOf("home", "explore", "notification", "chat", "user")
    val previousIds = allIds.filter { !wasHidden || it != "explore" }
    val nextIds = allIds.filter { !hidden || it != "explore" }
    val selectedId = previousIds[index.coerceIn(0, previousIds.lastIndex)]
    return nextIds.indexOf(selectedId).coerceAtLeast(0)
}

@Composable
private fun NavigationWrapper(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationType: MainNavigationType,
    navigationContentPosition: MainNavigationContentPosition,
    content: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = navigationType == MainNavigationType.PERMANENT_NAVIGATION_DRAWER) {
            NavigationDrawerContent(
                currentPosition = currentPosition,
                onChangePosition = onChangePosition,
                onReselected = onReselected,
                navigationItems = navigationItems,
                navigationContentPosition = navigationContentPosition
            )
        }
        AnimatedVisibility(visible = navigationType == MainNavigationType.NAVIGATION_RAIL) {
            NavigationRail(
                currentPosition = currentPosition,
                onChangePosition = onChangePosition,
                onReselected = onReselected,
                navigationItems = navigationItems,
                navigationContentPosition = navigationContentPosition
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationGraphicsApi::class)
@RootNavGraph(start = true)
@Destination
@Composable
fun MainPage(
    navigator: DestinationsNavigator,
    viewModel: MainViewModel = pageViewModel<MainUiIntent, MainViewModel>(emptyList()),
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val account = LocalAccount.current
    val accountUid = account?.uid?.toLongOrNull() ?: 0L
    val conversationsViewModel: ConversationsViewModel = hiltViewModel()
    val conversationsState by conversationsViewModel.state.collectAsState()
    val mutedChats = rememberMutedChats(accountUid)
    val chatUnreadCount = if (conversationsState.accountUid == accountUid) {
        conversationsState.conversations.alertCount(accountUid, mutedChats)
    } else 0L
    LaunchedEffect(accountUid) { conversationsViewModel.bindAccount(accountUid) }
    val windowHeightSizeClass by rememberUpdatedState(newValue = windowSizeClass.heightSizeClass)
    val windowWidthSizeClass by rememberUpdatedState(newValue = windowSizeClass.widthSizeClass)
    val foldingDevicePosture by LocalDevicePosture.current

    val messageCount by viewModel.uiState.collectPartialAsState(
        prop1 = MainUiState::messageCount,
        initial = 0
    )

    val notificationCountFlow = LocalNotificationCountFlow.current
    LaunchedEffect(null) {
        notificationCountFlow.collect {
            viewModel.send(MainUiIntent.NewMessage.Receive(it))
        }
    }

    val hideExplore by rememberPreferenceAsState(
        key = booleanPreferencesKey("hideExplore"),
        defaultValue = LocalContext.current.appPreferences.hideExplore
    )
    val defaultStart by rememberPreferenceAsState(
        key = intPreferencesKey("defaultStart"),
        defaultValue = LocalContext.current.appPreferences.defaultStart
    )
    val pageCount by remember {
        derivedStateOf {
            if (hideExplore) 4 else 5
        }
    }
    val pagerState = rememberPagerState(
        pageCount = { pageCount },
        initialPage = mapLegacyMainStartIndex(defaultStart, hideExplore)
    )

    var previousHideExplore by remember { mutableStateOf(hideExplore) }
    LaunchedEffect(hideExplore) {
        if (previousHideExplore != hideExplore) {
            val newIndex = mapMainIndexForExplore(pagerState.currentPage, previousHideExplore, hideExplore)
            previousHideExplore = hideExplore
            pagerState.scrollToPage(newIndex.coerceIn(0, pageCount - 1))
        }
    }

    val homeViewModel = if (account != null) {
        pageViewModel<HomeUiIntent, HomeViewModel>(listOf(HomeUiIntent.Refresh))
    } else pageViewModel()

    val coroutineScope = rememberCoroutineScope()
    val themeColors = ExtendedTheme.colors
    val navigationItems by remember(chatUnreadCount, accountUid, homeViewModel, conversationsViewModel) {
        derivedStateOf {
            listOfNotNull(
                NavigationItem(
                    id = "home",
                    icon = { AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_rounded_inventory_2) },
                    title = { stringResource(id = R.string.title_main) },
                    content = {
                        HomePage(
                            viewModel = homeViewModel,
                            canOpenExplore = !LocalContext.current.appPreferences.hideExplore
                        ) {
                            coroutineScope.launch {
                                pagerState.scrollToPage(1)
                            }
                        }
                    }
                ),
                if (hideExplore) null
                else NavigationItem(
                    id = "explore",
                    icon = {
                        AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_toy_fans)
                    },
                    title = { stringResource(id = R.string.title_explore) },
                    content = {
                        ExplorePage()
                    }
                ),
                NavigationItem(
                    id = "notification",
                    icon = {
                        AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_rounded_notifications)
                    },
                    title = { stringResource(id = R.string.title_notifications) },
                    badge = messageCount > 0,
                    badgeText = "$messageCount",
                    onClick = {
                        viewModel.send(MainUiIntent.NewMessage.Clear)
                    },
                    content = {
                        NotificationsPage()
                    }
                ),
                NavigationItem(
                    id = "chat",
                    icon = { AnimatedImageVector.animatedVectorResource(R.drawable.ic_animated_chat) },
                    title = { "聊天" },
                    badge = chatUnreadCount > 0L,
                    badgeText = if (chatUnreadCount > 99L) "99+" else "$chatUnreadCount",
                    content = { ConversationsPage(viewModel = conversationsViewModel) },
                ),
                NavigationItem(
                    id = "user",
                    icon = {
                        AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_rounded_person)
                    },
                    title = { stringResource(id = R.string.title_user) },
                    content = {
                        UserPage()
                    }
                ),
            ).toImmutableList()
        }
    }
    val navigationType by remember {
        derivedStateOf {
            when (windowWidthSizeClass) {
                WindowWidthSizeClass.Compact -> {
                    MainNavigationType.BOTTOM_NAVIGATION
                }

                WindowWidthSizeClass.Medium -> {
                    MainNavigationType.NAVIGATION_RAIL
                }

                WindowWidthSizeClass.Expanded -> {
                    if (foldingDevicePosture is DevicePosture.BookPosture) {
                        MainNavigationType.NAVIGATION_RAIL
                    } else {
                        MainNavigationType.PERMANENT_NAVIGATION_DRAWER
                    }
                }

                else -> {
                    MainNavigationType.BOTTOM_NAVIGATION
                }
            }
        }
    }

    /**
     * Content inside Navigation Rail/Drawer can also be positioned at top, bottom or center for
     * ergonomics and reachability depending upon the height of the device.
     */
    val navigationContentPosition by remember {
        derivedStateOf {
            when (windowHeightSizeClass) {
                WindowHeightSizeClass.Compact -> {
                    MainNavigationContentPosition.TOP
                }

                WindowHeightSizeClass.Medium,
                WindowHeightSizeClass.Expanded -> {
                    MainNavigationContentPosition.CENTER
                }

                else -> {
                    MainNavigationContentPosition.TOP
                }
            }
        }
    }
    val onReselected: (Int) -> Unit = {
        coroutineScope.emitGlobalEvent(
            GlobalEvent.Refresh(key = navigationItems[it].id)
        )
    }
    ProvideNavigator(navigator = navigator) {
        if (LocalWear.current) {
            var selected by rememberSaveable(accountUid) { mutableStateOf<String?>(null) }
            val holder = rememberSaveableStateHolder()
            val active = navigationItems.firstOrNull { it.id == selected }
            if (active == null) {
                WearList {
                    item { WearSection("贴吧 Lite") }
                    items(navigationItems.size) { index ->
                        val entry = navigationItems[index]
                        val icon = when (entry.id) {
                            "home" -> Icons.Rounded.Home
                            "explore" -> Icons.Rounded.Explore
                            "notification" -> Icons.Rounded.Notifications
                            "chat" -> Icons.Rounded.Chat
                            else -> Icons.Rounded.Person
                        }
                        WearAction(entry.title(false), icon, if (entry.badge) "${entry.badgeText} 条未读" else null) {
                            entry.onClick?.invoke()
                            selected = entry.id
                        }
                    }
                    item { WearAction("搜索", Icons.Rounded.Search) { navigator.navigate(SearchPageDestination) } }
                    item { WearAction("账号管理", Icons.Rounded.AccountCircle) { navigator.navigate(AccountManagePageDestination) } }
                    item { WearAction("设置", Icons.Rounded.Settings) { navigator.navigate(SettingsPageDestination) } }
                }
            } else {
                BackHandler { selected = null }
                holder.SaveableStateProvider(active.id) {
                    if (active.id == "home") HomePage(homeViewModel, !hideExplore) { selected = "explore" }
                    else active.content()
                }
            }
            return@ProvideNavigator
        }
        NavigationWrapper(
            currentPosition = pagerState.currentPage,
            onChangePosition = { coroutineScope.launch { pagerState.scrollToPage(it) } },
            onReselected = onReselected,
            navigationItems = navigationItems,
            navigationType = navigationType,
            navigationContentPosition = navigationContentPosition
        ) {
            MyScaffold(
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    AnimatedVisibility(visible = navigationType == MainNavigationType.BOTTOM_NAVIGATION) {
                        BottomNavigation(
                            currentPosition = pagerState.currentPage,
                            onChangePosition = {
                                coroutineScope.launch { pagerState.scrollToPage(it) }
                            },
                            onReselected = onReselected,
                            navigationItems = navigationItems,
                            themeColors = themeColors,
                        )
                    }
                }
            ) { paddingValues ->
                LazyLoadHorizontalPager(
                    contentPadding = paddingValues,
                    state = pagerState,
                    key = { navigationItems.getOrNull(it)?.id ?: "navigation-transition-$it" },
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top,
                    userScrollEnabled = false
                ) {
                    navigationItems.getOrNull(it)?.content?.invoke()
                }
            }
        }
    }
    BackHandler(enabled = !LocalWear.current && pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.scrollToPage(0)
        }
    }
}

