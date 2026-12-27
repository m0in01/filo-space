package com.foliospace

import kotlinx.coroutines.flow.first
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.foliospace.data.*
import kotlinx.coroutines.*

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-mdpi")
class VisualTest {
    // Release the previous test’s Room singleton before launching the activity.
    init { FolioDatabase.closeForRestore() }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    @Test fun firstLaunchAndReturn(){
        val launch=android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val a=ui.activity
        val original=a.intent
        try {
        ui.runOnIdle {
            a.setIntent(launch)
            a.getSharedPreferences("folio_about",0).edit().clear().commit()
            Assert.assertFalse(firstLaunch(a,android.content.Intent(android.content.Intent.ACTION_SEND)))
            Assert.assertTrue(firstLaunch(a,launch))
            a.setContent{androidx.compose.material3.MaterialTheme{DeveloperIntro()}}
        }
        waitText("Welcome to Folio")
        tap("Start using Folio")
        ui.onNodeWithText("Welcome to Folio").assertDoesNotExist()
        Assert.assertFalse(firstLaunch(a,launch))
        } finally { a.setIntent(original) }
    }
    @Test fun aboutAndTagColors(){
        tap("Settings")
        waitText("About us")
        ui.onNodeWithText("About us").performScrollTo()
        tap("About us")
        waitText("m0in.01")
        shot("about")
        val white=androidx.compose.ui.graphics.Color.White
        val red=androidx.compose.ui.graphics.Color.Red
        val tint=stackTint(white,red)
        Assert.assertTrue(tint.red>tint.green && tint.green>.8f)
        Assert.assertEquals(white,stackTint(white,null))
        Assert.assertEquals(18,stackPalette.distinct().size)
    }
    fun shot(name:String) {
        ui.waitForIdle()
        val image=ui.runOnIdle { val v=ui.activity.window.decorView;android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888).also{ v.draw(android.graphics.Canvas(it)) } }
        val file=java.io.File("build/reports/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
    }
    fun tap(text:String) {
        ui.onAllNodes(hasText(text) and hasClickAction()).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitForIdle()
    }
    fun waitText(text:String) {
        ui.waitUntil(5000){ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()}
        ui.waitForIdle()
    }
    fun icon(label:String){
        ui.onAllNodes(hasContentDescription(label) and hasClickAction()).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitForIdle()
    }
    @Test fun framingClampsAndRoundtrips(){
        val start=Framing()
        Assert.assertEquals(start,Framing.read("NaN,4,2"))
        val edge=start.pan(100f,100f,200,100,-200f,150f,1f)
        Assert.assertEquals(Framing(1f,1f,.5f),edge)
        val zoom=edge.pan(100f,100f,200,100,0f,0f,10f)
        Assert.assertEquals(5f,zoom.zoom)
        Assert.assertEquals(zoom,Framing.read(zoom.encode()))
        val vertical=start.pan(100f,100f,100,200,0f,80f,2f)
        Assert.assertTrue(vertical.y in 0f..0.49f)
    }
    @Test fun coverAndSettings(){
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        runBlocking(Dispatchers.IO){
            repo.createBundle(null,"Daily Tasks")
            repo.createBundle(null,"Entertainment")
        }
        waitText("Entertainment")
        ui.waitUntil(7000){ui.onAllNodesWithContentDescription("Cover photo",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
        shot("cover")
        icon("Change cover")
        waitText("Crop cover")
        ui.waitUntil(5000){ui.onAllNodes(hasText("Save") and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
        ui.onNode(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.SetProgress))
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(2.5f)}
        tap("Save")
        ui.waitForIdle()
        Assert.assertEquals(2.5f,Framing.read(ui.activity.getSharedPreferences("folio_preferences",0).getString("coverFrame","")!!).zoom)
        tap("Settings")
        shot("settings")
    }

    @Test fun privateStackSelectionAndQuickAdd() {
        val now=System.currentTimeMillis()
        val json="""{"scope":"","rows":[
            {"id":"s1","kind":"stack","name":"Journal"},
            {"id":"t1","kind":"tag","stackId":"s1","name":"Personal","color":"#8040c3"},
            {"id":"t2","kind":"tag","stackId":"s1","name":"Travel","color":"#388647"},
            {"id":"n1","name":"Lakes","text":"Walk around the lake","time":${now-900000},"stackId":"s1","tagIds":["t2"]},
            {"id":"n2","name":"Reading","text":"Short stories","time":${now-90000},"stackId":"s1","tagIds":["t1"]},
            {"id":"n3","name":"Unsorted","text":"Other pages","time":3}
        ]}"""
        val index=androidx.compose.runtime.mutableStateOf(VaultIndex(json))
        var cmd=org.json.JSONObject()
        ui.runOnUiThread {ui.activity.setContent{
            PrivateStacks(index.value){cmd=it}
        }}
        waitText("Journal")
        ui.onNodeWithText("Lakes").assertDoesNotExist()
        icon("Add to Journal")
        tap("Note")
        Assert.assertEquals("note",cmd.getString("op"))
        Assert.assertEquals("s1",cmd.getString("id"))
        tap("Journal")
        Assert.assertEquals("openStack",cmd.getString("op"))
        ui.runOnIdle {index.value=VaultIndex(org.json.JSONObject(json).put("scope","s1").toString())}
        waitText("Reading")
        ui.onNodeWithText("Unsorted").assertDoesNotExist()
        shot("private-stack")
        tap("Travel")
        ui.onNodeWithText("Reading").assertDoesNotExist()
        icon("New entry")
        tap("Canvas")
        Assert.assertEquals("canvas",cmd.getString("op"))
        Assert.assertEquals("s1",cmd.getString("id"))
        Assert.assertEquals("t2",cmd.getString("value"))
        tap("Lakes")
        Assert.assertEquals("edit",cmd.getString("op"))
        Assert.assertEquals("n1",cmd.getString("id"))
    }
    @Test fun sweepReplaysOnNavigationButNotRecomposition(){
        val page=androidx.compose.runtime.mutableIntStateOf(1)
        val reduced=androidx.compose.runtime.mutableStateOf(false)
        val title=androidx.compose.runtime.mutableStateOf("Garden")
        ui.runOnUiThread { ui.activity.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalMotion provides if(reduced.value)"Reduced" else "Smooth"){
                StackScreen(androidx.compose.ui.Modifier,androidx.compose.foundation.lazy.rememberLazyListState(),false,page.intValue){
                    item {StackHeading(title.value,listOf(androidx.compose.ui.graphics.Color.Red),{},{})}
                }
            }
        }}
        ui.waitForIdle()
        fun red()=ui.runOnIdle{
            val v=ui.activity.window.decorView
            val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
            var count=0
            for(x in b.width-60 until b.width)for(y in 0 until 125){
                val c=b.getPixel(x,y)
                if(android.graphics.Color.red(c)>230&&android.graphics.Color.green(c)<35)count++
            }
            count
        }
        val full=red()
        Assert.assertTrue(full>150)
        ui.mainClock.autoAdvance=false
        try {
            ui.runOnUiThread{page.intValue++}
            ui.mainClock.advanceTimeByFrame()
            ui.waitForIdle()
            println("Start ring "+red())
            repeat(4){
                ui.mainClock.advanceTimeBy(32)
                ui.waitForIdle()
                println("Frame ring "+red())
            }
            val partial=red()
            Assert.assertTrue("partial $partial, complete $full",partial in 1 until full)
            ui.mainClock.advanceTimeBy(600)
            Assert.assertEquals(full,red())
            ui.runOnUiThread{title.value="Updated"}
            ui.mainClock.advanceTimeBy(64)
            Assert.assertEquals(full,red())
            ui.runOnUiThread{reduced.value=true;page.intValue++}
            ui.mainClock.advanceTimeBy(64)
            Assert.assertEquals(full,red())
        }finally{ui.mainClock.autoAdvance=true}
    }
    @Test fun stackRingsAndQuickAdd() {
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        runBlocking(Dispatchers.IO) {
            listOf("Reading list" to 5, "Garden" to 2, "Travel" to 2, "Recipes" to 1,
                "Films" to 1, "Personal" to 1, "Projects" to 1).forEach { (title,count)->
                val id=repo.createBundle(null,title)
                repeat(count-1){i->
                    repo.createTag(id,"Tag "+(i+2),freshColor(repo.dao.usedTagColors()),i+1)
                }
            }
        }
        // The dashboard can feature just two of the seven stacks.
        ui.waitUntil(7000){ui.onAllNodesWithContentDescription("Switch layout").fetchSemanticsNodes().isNotEmpty()}
        icon("Switch layout")
        waitText("Reading list")
        ui.waitUntil(7000){ui.onAllNodesWithContentDescription("5 tag colours",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
        shot("rings")
        icon("Add to Garden")
        waitText("Checklist")
    }
    @Test fun preview() {
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        runBlocking(Dispatchers.IO) {
            val bundle=repo.createBundle(null,"Personal")
            listOf("Shopping","Studio","Weekend","Ideas").forEachIndexed{i,n->
                val tag=repo.createTag(bundle,n,listOf("#DC3131","#20BB83","#A14494","#CB9322")[i],i)
                val item=repo.createEntry(bundle,if(i==0)EntryTypes.CHECKLIST else EntryTypes.NOTE,listOf("Groceries","Sketch ideas","Places to see","Reading list")[i])
                repo.dao.insertEntryTags(listOf(EntryTagCrossRef(item,tag)))
                if(i==0) listOf("Apples","Milk and honey","Fresh bread","Cinnamon").forEachIndexed { k,v->repo.addChecklistItem(item,v,k) }
                else repo.dao.saveContent(item,listOf("Groceries","Sketch ideas","Places to see","Reading list")[i],"A few things to remember\nAdd to the list later",16,System.currentTimeMillis()+i)
            }
        }
        waitText("Personal")
        shot("home")
        icon("Switch layout")
        waitText("Personal")
        shot("compact")
        tap("Personal")
        waitText("Shopping")
        waitText("Groceries")
        shot("bundle")
        tap("Shopping")
        waitText("3 entries hidden by filters")
        shot("filtered")
        tap("Groceries")
        waitText("Cinnamon")
        icon("Complete task")
        ui.waitUntil(4000){ui.onAllNodesWithContentDescription("Reopen task").fetchSemanticsNodes().isNotEmpty()}
        shot("tasks")
        tap("Studio")
        ui.waitUntil(4000){runBlocking(Dispatchers.IO){repo.observeTagsForEntry(repo.searchEntries("Groceries").first().first().id).first().size==2}}
        ui.waitUntil(5000){ui.onAllNodes(hasText("Studio") and isSelected()).fetchSemanticsNodes().isNotEmpty()}
        ui.mainClock.advanceTimeBy(400)
        shot("retinted")
        icon("Entry menu")
        tap("Link tracker")
        waitText("New tracker")
        shot("tracker")
        icon("Back to entry")
        icon("Back")
        waitText("3 entries hidden by filters")
        tap("All")
        icon("Manage")
        waitText("Look & feel")
        shot("manage")
        tap("Look & feel")
        tap("Grid")
        icon("Back")
        icon("Back")
        waitText("Sketch ideas")
        shot("grid")
        tap("Sketch ideas")
        waitText("Personal")
        ui.waitUntil(5000){ui.onAllNodes(hasSetTextAction() and hasText("Sketch ideas")).fetchSemanticsNodes().isNotEmpty()}
        if(ui.onAllNodesWithContentDescription("Bold").fetchSemanticsNodes().isEmpty())icon("Formatting")
        ui.onNodeWithContentDescription("Bold").assertExists()
        shot("format")
    }
    @Test fun bundleThemeAndActions(){
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        val b=runBlocking(Dispatchers.IO){repo.createBundle(null,"Books")}
        val prefs=ui.activity.getSharedPreferences("folio_preferences",0)
        val before=prefs.getString("background","default")
        waitText("Books")
        tap("Books")
        waitText("Add to this stack")
        icon("Manage")
        tap("Details & colours")
        tap("Custom background")
        tap("Exact")
        ui.onAllNodes(hasSetTextAction()).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText){
            it(androidx.compose.ui.text.AnnotatedString("#21212B"))
        }
        tap("Select colour")
        tap("Save")
        Assert.assertEquals(before,prefs.getString("background","default"))
        Assert.assertEquals("#21212B",prefs.getString("bundleBg$b",""))
        Assert.assertEquals("custom",prefs.getString("bundleTheme$b",""))
        icon("Back")
        icon("Add to stack")
        tap("Take photo or video")
        waitText("Record video")
        ui.onNodeWithText("Take photo").assertExists()
    }

    @Test fun inlineTasksAndNoteFormatting(){
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        val task=runBlocking(Dispatchers.IO){
            val b=repo.createBundle(null,"Personal project")
            repo.createEntry(b,EntryTypes.NOTE,"Draft idea")
            repo.createEntry(b,EntryTypes.CHECKLIST,"Errands")
        }
        waitText("Personal project")
        tap("Personal project")
        waitText("Errands")
        tap("Errands")
        waitText("New task")
        fun setText(text:String){
            ui.onAllNodes(hasSetTextAction()).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText){
                it(androidx.compose.ui.text.AnnotatedString(text))
            }
            ui.waitForIdle()
        }
        setText("Reserve tickets")
        icon("Add task")
        waitText("Reserve tickets")
        tap("Reserve tickets")
        setText("Collect tickets")
        icon("Save task")
        waitText("Collect tickets")
        ui.waitUntil(4000){runBlocking(Dispatchers.IO){repo.observeChecklistItems(task).first().singleOrNull()?.text=="Collect tickets"}}
        icon("Back")
        waitText("Draft idea")
        tap("Draft idea")
        waitText("Start writing…")
        setText("Try this")
        if(ui.onAllNodesWithContentDescription("Bold").fetchSemanticsNodes().isEmpty())icon("Formatting")
        icon("Bold")
        ui.onNodeWithContentDescription("Bold").assertIsSelected()
        setText("Try this today")
        ui.onNodeWithText("Try this today").assertExists()
        icon("Bold")
        setText("Try this today and tomorrow")
        shot("bold")
        icon("AddCircle")
        tap("Read")
        icon("Back")
        ui.waitUntil(5000){runBlocking(Dispatchers.IO){repo.searchEntries("Draft idea").first().first().body=="Try this** today** and tomorrow"}}
        waitText("Draft idea")
        tap("Draft idea")
        waitText("Try this today and tomorrow")
        ui.waitUntil(5000){ui.onAllNodes(hasSetTextAction() and hasText("Try this today and tomorrow")).fetchSemanticsNodes().isNotEmpty()}
        ui.onAllNodes(hasSetTextAction() and hasText("Try this today and tomorrow")).onFirst().assertExists()
    }

    @Test fun numberToolbarContinuesAndEnds(){
        val repo=FolioRepository(FolioDatabase.getInstance(ui.activity).folioDao())
        runBlocking(Dispatchers.IO){
            val id=repo.createBundle(null,"Studio trip")
            repo.createEntry(id,EntryTypes.NOTE,"Itinerary")
        }
        waitText("Studio trip")
        tap("Studio trip")
        waitText("Itinerary")
        tap("Itinerary")
        waitText("Start writing…")
        icon("Formatting")
        icon("Numbers")
        ui.onNodeWithText("1. ").assertExists()
        ui.onNodeWithContentDescription("Numbers").assertIsSelected()
        fun write(s:String){
            ui.onAllNodes(hasSetTextAction()).onLast().performTextInput(s)
            ui.waitForIdle()
        }
        write("Pack")
        write("\n")
        write("Catch the train")
        ui.onNodeWithText("1. Pack\n2. Catch the train").assertExists()
        shot("numbered")
        write("\n");write("\n")
        ui.onNodeWithText("1. Pack\n2. Catch the train\n").assertExists()

        icon("Bullets")
        ui.onNodeWithContentDescription("Bullets").assertIsSelected()
        write("Camera")
        write("\n")
        write("Film")
        ui.onNodeWithText("1. Pack\n2. Catch the train\n• Camera\n• Film").assertExists()
        shot("bullets")
    }
}
