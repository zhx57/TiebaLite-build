package com.huanchengfly.tieba.post

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.wear.LocalWear
import com.huanchengfly.tieba.post.ui.wear.WearRoot
import com.huanchengfly.tieba.post.ui.wear.WearSections
import org.junit.Rule
import org.junit.Test

class WearNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun smallRoundMenuOpensSelectedPage() {
        compose.setContent {
            val watch = Configuration(LocalConfiguration.current).apply {
                screenWidthDp = 192
                screenHeightDp = 192
                screenLayout = (screenLayout and Configuration.SCREENLAYOUT_ROUND_MASK.inv()) or
                    Configuration.SCREENLAYOUT_ROUND_YES
            }
            CompositionLocalProvider(LocalConfiguration provides watch) {
                Box(Modifier.size(192.dp).testTag("watch")) {
                    WearRoot {
                        check(LocalWear.current)
                        WearSections(listOf("首页", "发现", "通知", "聊天", "我的")) { index ->
                            androidx.wear.compose.material3.Text("页面 $index")
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("首页").assertIsDisplayed()
        compose.onNodeWithTag("watch").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithText("我的").assertIsDisplayed().performClick()
        compose.onNodeWithText("页面 4").assertIsDisplayed()
    }
}
