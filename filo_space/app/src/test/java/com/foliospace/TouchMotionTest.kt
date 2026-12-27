package com.foliospace

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class TouchMotionTest {
    init { com.foliospace.data.FolioDatabase.closeForRestore() }
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()

    private fun frame(name:String){
        val file=java.io.File("build/reports/press-$name.png")
        file.parentFile!!.mkdirs()
        ui.runOnIdle {
            val v=ui.activity.window.decorView
            val bmp=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            file.outputStream().use{bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
        }
    }
    private fun press(name:String,animated:Boolean=true){
        // Wait for Room to replace the loading placeholder before driving the touch.
        ui.waitUntil(7000){ui.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()}
        val target=if(name=="Motion tag")ui.onNode(hasText(name) and isNotSelected()) else ui.onNodeWithText(name)
        if(name!="Settings")target.performScrollTo()
        ui.waitForIdle()
        ui.mainClock.autoAdvance=false
        try {
            val before=target.fetchSemanticsNode().boundsInRoot.width
            frame(name+"-rest")
            target.performTouchInput{down(center)}
            ui.mainClock.advanceTimeBy(128)
            val held=target.fetchSemanticsNode().boundsInRoot.width
            frame(name+"-held")
            target.performTouchInput{up()}
            if(animated)Assert.assertTrue("No compression on $name ($before to $held)",held<before*.98f)
            else Assert.assertEquals(before,held,.1f)
        } finally {ui.mainClock.autoAdvance=true}
        ui.waitForIdle()
    }
    @Test fun heatmapCompressesBeforeOpening(){
        press("Heatmap")
        ui.waitUntil(4000){ui.onAllNodesWithText("Earlier").fetchSemanticsNodes().isNotEmpty()}
    }
    @Test fun activityCompressesBeforeOpening(){
        press("Activity")
        ui.waitUntil(4000){ui.onAllNodesWithText("Activity this week").fetchSemanticsNodes().isNotEmpty()}
    }
    @Test fun settingsAndMotionChips(){
        press("Settings")
        press("Font and motion")
        press("Reduced")
        ui.onNodeWithText("Reduced").assertIsSelected()
        press("Smooth",false)
        ui.onNodeWithText("Smooth").assertIsSelected()
    }
    @Test fun pressBundleTagAndTask(){
        val repo=com.foliospace.data.FolioRepository(com.foliospace.data.FolioDatabase.getInstance(ui.activity).folioDao())
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO){
            val id=repo.createBundle(null,"Motion test")
            val tag=repo.createTag(id,"Motion tag","#D45532",0)
            val entry=repo.createEntry(id,com.foliospace.data.EntryTypes.CHECKLIST,"Packing")
            repo.dao.insertEntryTags(listOf(com.foliospace.data.EntryTagCrossRef(entry,tag)))
            repo.addChecklistItem(entry,"Passport",0)
        }
        ui.onNodeWithContentDescription("Switch layout").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        for(name in listOf("Motion test","Motion tag","Packing","Passport")){
            ui.waitUntil(5000){ui.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()}
            press(name)
        }
        ui.onNodeWithContentDescription("Save task").assertExists()
    }
    @Test fun largeListOnlyComposesVisibleCards(){
        val repo=com.foliospace.data.FolioRepository(com.foliospace.data.FolioDatabase.getInstance(ui.activity).folioDao())
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO){
            val id=repo.createBundle(null,"Long list")
            repeat(250){i->repo.dao.insertEntry(com.foliospace.data.EntryEntity(bundleId=id,type="note",title="Perf item $i",createdAt=i.toLong()))}
        }
        ui.onNodeWithContentDescription("Switch layout").performClick()
        ui.waitUntil(5000){ui.onAllNodesWithText("Long list").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Long list").performClick()
        val cards=ui.onAllNodesWithText("Perf item",substring=true)
        ui.waitUntil(5000){cards.fetchSemanticsNodes().isNotEmpty()}
        val count=cards.fetchSemanticsNodes().size
        println("Cards composed on open: $count of 250")
        Assert.assertTrue(count in 1..24)
        ui.onNodeWithText("Perf item 0").assertDoesNotExist()
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(250)
        ui.onNodeWithText("Perf item 0").assertIsDisplayed()
    }
}
