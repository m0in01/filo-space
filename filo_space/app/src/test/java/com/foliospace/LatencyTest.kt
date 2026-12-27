package com.foliospace

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class LatencyTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun tapDoesNotWaitForAnimation(){
        var clicks=0
        ui.runOnUiThread { ui.activity.setContent { Text("Tap",Modifier.size(100.dp).pressClick { clicks++ }) } }
        ui.waitForIdle()
        val tap=ui.onNodeWithText("Tap")
        ui.mainClock.autoAdvance=false
        try {
            val width=tap.fetchSemanticsNode().boundsInRoot.width
            tap.performTouchInput { down(center) }
            ui.mainClock.advanceTimeByFrame()
            Assert.assertTrue(tap.fetchSemanticsNode().boundsInRoot.width<width*.99f)
            tap.performTouchInput { up() }
            ui.runOnUiThread { Assert.assertEquals(1,clicks) }
            tap.performTouchInput { down(center); cancel() }
            repeat(3){ tap.performTouchInput { down(center);up() } }
            ui.runOnUiThread { Assert.assertEquals(4,clicks) }
            ui.mainClock.advanceTimeBy(240)
            Assert.assertEquals(width,tap.fetchSemanticsNode().boundsInRoot.width,.1f)
        } finally {ui.mainClock.autoAdvance=true}
    }

    @Test fun liveAccentLeavesPaperAndTextAlone(){
        val accent=androidx.compose.runtime.mutableStateOf("#A01020")
        val paper=androidx.compose.runtime.mutableStateOf("#F0F1F2")
        lateinit var colors:androidx.compose.material3.ColorScheme
        ui.runOnUiThread {ui.activity.setContent{
            FolioTheme("custom",accent.value,paper.value){
                colors=androidx.compose.material3.MaterialTheme.colorScheme
                Text("Test")
            }
        }}
        ui.waitForIdle()
        val first=colors
        ui.runOnIdle{accent.value="#2347D3"}
        ui.waitForIdle()
        Assert.assertNotEquals(first.primary,colors.primary)
        Assert.assertEquals(first.background,colors.background)
        Assert.assertEquals(first.surface,colors.surface)
        Assert.assertEquals(first.onSurface,colors.onSurface)
        ui.runOnIdle{paper.value="#111111"}
        ui.waitForIdle()
        Assert.assertNotEquals(first.background,colors.background)
        Assert.assertNotEquals(first.onSurface,colors.onSurface)
        Assert.assertEquals("#2347D3",accent.value)
    }
}
