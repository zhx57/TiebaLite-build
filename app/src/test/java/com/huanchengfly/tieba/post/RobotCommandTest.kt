package com.huanchengfly.tieba.post

import com.huanchengfly.tieba.post.ui.page.chat.matchesRobotCommand
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RobotCommandTest {
    @Test
    fun commandStaysBoundOnlyWhileMentionAndSkillAreIntact() {
        assertTrue(matchesRobotCommand("@小助手+ /签到 贴吧", "小助手+", "/签到"))
        assertTrue(matchesRobotCommand("@小助手+ /签到", "小助手+", "/签到"))
        assertFalse(matchesRobotCommand("@小助手+ /签到表", "小助手+", "/签到"))
        assertFalse(matchesRobotCommand("@小助手+ ", "小助手+", "/签到"))
        assertFalse(matchesRobotCommand("@另一个 /签到", "小助手+", "/签到"))
    }
}
