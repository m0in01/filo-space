package com.foliospace

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import com.foliospace.data.FolioDatabase
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class FinishTest {
    init { FolioDatabase.closeForRestore() }
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun waitText(text:String) {
        ui.waitUntil(7000){ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()}
        ui.waitForIdle()
    }
    @Test fun dashboardRowsAndNoteShortcut(){
        waitText("New note")
        val activity=ui.onNodeWithText("Activity").fetchSemanticsNode().boundsInRoot
        val heat=ui.onNodeWithText("Heatmap").fetchSemanticsNode().boundsInRoot
        Assert.assertEquals(activity.top,heat.top,1f)
        Assert.assertEquals(activity.bottom,heat.bottom,1f)
        ui.onNodeWithText("New note").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitText("Create note")
    }
    @Test fun checklistShortcut(){
        waitText("New checklist")
        ui.onNodeWithText("New checklist").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitText("Create checklist")
    }
    @Test fun dismissKeepsPanelMountedUntilMotionCompletes(){
        waitText("Heatmap")
        ui.onNodeWithText("Heatmap").performScrollTo().performClick()
        waitText("Earlier")
        ui.mainClock.autoAdvance=false
        try {
            ui.runOnUiThread{ui.activity.onBackPressedDispatcher.onBackPressed()}
            ui.mainClock.advanceTimeBy(64)
            ui.onNodeWithText("Earlier").assertExists()
            ui.mainClock.advanceTimeBy(420)
            ui.onNodeWithText("Earlier").assertDoesNotExist()
        } finally {ui.mainClock.autoAdvance=true}
        ui.onNodeWithText("Heatmap").assertExists()
    }
}
