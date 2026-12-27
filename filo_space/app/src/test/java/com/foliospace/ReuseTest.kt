package com.foliospace

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.room.RoomDatabase
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import com.foliospace.data.*
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class ReuseTest {
    private val reads=AtomicInteger()
    init {
        FolioDatabase.closeForRestore()
        val ctx=RuntimeEnvironment.getApplication()
        ctx.getSharedPreferences("folio_preferences",0).edit().putString("motion","Reduced").commit()
        val db=Room.inMemoryDatabaseBuilder(ctx,FolioDatabase::class.java).setQueryCallback(
            RoomDatabase.QueryCallback { sql,_ ->
                if(sql.contains("SELECT",true) && !sql.contains("room_",true))reads.incrementAndGet()
            },java.util.concurrent.Executor{it.run()}).build()
        FolioDatabase::class.java.getDeclaredField("instance").apply{isAccessible=true}.set(null,db)
        runBlocking(Dispatchers.IO){db.folioDao().setupDashboard()}
    }
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun repeatTabLoop() {
        fun settle(){
            repeat(3){ui.waitForIdle();Thread.sleep(80)}
        }
        fun loop():Int{
            reads.set(0)
            for((from,to) in listOf("Files" to "Media","Insights" to "Create tracker","Settings" to "Font and motion","Home" to "Workout")){
                ui.onNode(hasText(from) and hasClickAction()).performClick()
                ui.waitUntil(6000){ui.onAllNodesWithText(to).fetchSemanticsNodes().isNotEmpty()}
                settle()
            }
            return reads.get()
        }
        settle()
        println("First tab loop SELECT count = "+loop())
        val warm=loop()
        println("Second tab loop SELECT count = "+warm)
        Assert.assertTrue("Second tab loop SELECT count = "+warm,warm<5)
    }

    @Test fun repeatedCaptureUsesActivityWindow() {
        val hint="What’s on your mind?"
        repeat(3) {
            ui.onNodeWithText(hint).performScrollTo().performClick()
            ui.onNodeWithText("Quick capture").assertIsDisplayed()
            ui.onAllNodes(isRoot()).assertCountEquals(1)
            ui.runOnIdle{ui.activity.onBackPressedDispatcher.onBackPressed()}
            ui.onNodeWithText("Quick capture").assertDoesNotExist()
        }
        ui.onNodeWithText(hint).performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Remember this")
        ui.onNodeWithText("Save").performClick()
        ui.waitUntil(5000){ui.onAllNodesWithText("Remember this").fetchSemanticsNodes().isNotEmpty()}
    }
    @Test fun longestFrameIncludesStage(){
        val check=TapSamples()
        check.release(10,"Home")
        check.record(11,140000000,16000000,mapOf("layout" to 68000000L,"input" to 700000L))
        check.record(12,45000000,16000000,mapOf("input" to 30000000L))
        Assert.assertTrue(check.report().endsWith("layout 68 ms"))
    }
}
