package com.foliospace

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.foliospace.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class ActionTest {
    init { FolioDatabase.closeForRestore() }
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun delayedFrameUsesTimeSinceRelease(){
        Assert.assertEquals(.8f,pressProgress(10,90_000_000L,100),.001f)
        Assert.assertEquals(1f,pressProgress(10,210_000_000L,100),0f)
        Assert.assertEquals(0f,pressProgress(10,9_000_000L,100),0f)
    }
    @Test fun onlyFramesFollowingTapsCount(){
        val samples=TapSamples()
        samples.release(1_000_000_000L,"Home")
        samples.record(900_000_000L,90_000_000,16_000_000)
        samples.record(1_014_000_000L,8_000_000,16_000_000)
        samples.record(1_022_000_000L,35_000_000,16_000_000)
        samples.record(1_600_000_000L,70_000_000,16_000_000)
        Assert.assertEquals("Home · 1/2 over budget · 35 ms worst",samples.report())
    }
    @Test fun firstEditorSnapshotIncludesTasksAndTags(){
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        runBlocking(Dispatchers.IO){
            val bundle=repo.createBundle(null,"Action test")
            val tag=repo.createTag(bundle,"Travel","#CD3456",0)
            val entry=repo.createEntry(bundle,EntryTypes.CHECKLIST,"Weekend")
            repo.dao.insertEntryTags(listOf(EntryTagCrossRef(entry,tag)))
            repo.addChecklistItem(entry,"Towel",0)
            val first=withTimeout(5000){repo.editorData(entry).first()}
            Assert.assertEquals("Action test",first.owner?.title)
            Assert.assertEquals("Travel",first.assigned.single().name)
            Assert.assertEquals("Towel",first.tasks.single().text)
            Assert.assertEquals(tag,first.assigned.single().id)
            Assert.assertEquals(listOf("General","Travel"), first.tags.map{it.name}.sorted())
            Assert.assertTrue(first.tags.containsAll(first.assigned))
        }
    }
    @Test fun realTapsNavigateAndReturnToRest(){
        val tabs=listOf("Files" to "Media","Insights" to "Create tracker","Settings" to "Font and motion","Home" to "Heatmap")
        for((label,target) in tabs){
            val tab=ui.onNode(hasText(label) and hasClickAction())
            val before=tab.fetchSemanticsNode().boundsInRoot.width
            tab.performTouchInput { down(center);advanceEventTime(16);up() }
            ui.waitUntil(5000){ui.onAllNodesWithText(target).fetchSemanticsNodes().isNotEmpty()}
            ui.waitForIdle()
            Assert.assertEquals(before,tab.fetchSemanticsNode().boundsInRoot.width,1f)
        }
    }
}
